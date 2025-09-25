package com.highlight.post.service.impl;

import com.highlight.post.dto.*;
import com.highlight.post.entity.SpordUser;
import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import com.highlight.post.entity.primary_user_data.cascadetables.UserImages;
import com.highlight.post.entity.redis.HighlightStorage;
import com.highlight.post.entity.redis.ReelsHistory;
import com.highlight.post.entity.request.ReelRequest;
import com.highlight.post.entity.request.ReelStatusRequest;
import com.highlight.post.entity.request.queue.AddRequestDto;
import com.highlight.post.entity.request.queue.GetReelsDto;
import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.enums.*;
import com.highlight.post.repository.CommentRepository;
import com.highlight.post.repository.ReelStorageRepository;
import com.highlight.post.repository.ReelsHistoryRepository;
import com.highlight.post.repository.ShareRepository;
import com.highlight.post.service.RedisQueueService;
import com.highlight.post.service.ReelsFeedRetrieveService;
import com.highlight.post.service.ReelsQueueService;
import com.highlight.post.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.security.Principal;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

import static com.highlight.post.enums.RegistrationType.REGISTRATION_TYPE_CLUB;
import static com.highlight.post.util.DefaultCommonResponse.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReelsQueueServiceImpl implements ReelsQueueService {

    private final RedisQueueService redisQueueService;
    private final ReelsHistoryRepository reelsHistoryRepository;
    private final CommentRepository commentRepository;
    private final ShareRepository shareRepository;
    private final ReelStorageRepository reelStorageRepository;
    private final ReelsFeedRetrieveService reelsFeedRetrieveService;
    private final UserService userService;

    private ReelRequest createReelsRequest(GetReelsDto userRequestDto, int size, Principal principal) {
        log.info("LOG:: size : {}", size);
        SpordUser spordUser = (SpordUser) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
        log.info("LOG:: createReelsRequest userRequestDto {} ", userRequestDto);
        PrimaryUserDetails primaryUserDetails = userRequestDto.getPrimaryUserDetails();
        Sport primarySport = null;

        // Use a more concise approach to set primarySport based on a registration type
        switch (primaryUserDetails.getRegistrationType()) {
            case REGISTRATION_TYPE_FAN:
                primarySport = primaryUserDetails.getFavSport();
                break;
            case REGISTRATION_TYPE_CLUB:
                primarySport = primaryUserDetails.getClubSport();
                break;
            case REGISTRATION_TYPE_PLAYER, REGISTRATION_TYPE_OTHER_PROFESSIONAL:
                primarySport = primaryUserDetails.getPrimarySport();
                break;
            default:
                // Optionally handle unknown registration types if needed
                break;
        }

        // Building the ReelRequest
        return ReelRequest.builder()
                .userName(primaryUserDetails.getAuthUserId())
                .role(UserRole.valueOf(spordUser.getRole()))
                .primarySport(primarySport)
                .secondarySport(primaryUserDetails.getSecondaryFavSports() != null
                        ? primaryUserDetails.getSecondaryFavSports()
                        : new HashSet<>())
                .country(primaryUserDetails.getResidenceData() != null
                        ? primaryUserDetails.getResidenceData().getCountryOfResidence()
                        : primaryUserDetails.getClubCountry())
                .regDate(primaryUserDetails.getCreatedDate())
                .postCount(size == 0 ? userRequestDto.getNoOfPosts() : size)
                .build();
    }

    public Mono<Void> updateQueueWhenEmpty(ReelRequest reelsRequestDto, GetReelsDto userRequestDto) {
        return reelsFeedRetrieveService.getReelIdsByUserDetails(reelsRequestDto)
                .flatMap(temp -> {
                    log.info("LOG:: updateQueueWhenEmpty temp {} ", temp);
                    if (temp != null && !temp.isEmpty()) {
                        temp.forEach(id -> redisQueueService.leftPush(userRequestDto.getAuthUserId(), id.toString()));
                    }
                    return Mono.empty();
                })
                .onErrorResume(e -> {
                    log.error("Error occurred while processing request", e);
                    return Mono.empty();
                }).then();
    }

    private HighlightsDto convertToHighlightsDto(PrimaryUserDetails primaryUserDetails, String authUserId, HighlightModel highlights) {
        if (primaryUserDetails.getAuthUserId() == null) {
            return HighlightsDto.builder().build();
        }

        if(primaryUserDetails.getBlockedByList().contains(authUserId)){
            log.info("LOG :: Blocked User post : {}",authUserId);
            return HighlightsDto.builder().build();
        }

        String profileImageUrl = primaryUserDetails.getUserImage().stream()
                .filter(userImages -> userImages.getImageType().equals(getImageType(primaryUserDetails)))
                .map(UserImages::getImageUrl)
                .findFirst()
                .orElse("");

        Sport sport = getSport(primaryUserDetails);

        return HighlightsDto.builder()
                .id(highlights.getId())
                .authUserId(primaryUserDetails.getAuthUserId())
                .videoUrl(highlights.getVideoUrl())
                .thumbnailUrl(highlights.getThumbnailUrl())
                .caption(highlights.getCaption())
                .sport(sport)
                .role(primaryUserDetails.getRoles() != null && !primaryUserDetails.getRoles().isEmpty() ? primaryUserDetails.getRoles().get(0) : null)
                .likes(highlights.getLikeTypes())
                .likesCount(highlights.getLikes().size())
                .shareCount(highlights.getShare().size())
                .fullName(primaryUserDetails.getFullName())
                .profileImageUrl(profileImageUrl)
                .premium(primaryUserDetails.isPremium())
                .verified(primaryUserDetails.isVerified())
                .status(highlights.getStatus())
                .createdAt(highlights.getCreatedAt())
                .updatedAt(highlights.getUpdatedAt())
                .isCommented(isCommentedForCurrentUser(highlights.getId(), authUserId))
                .isShared(isSharedForCurrentUser(highlights.getId(), authUserId))
                .build();
    }

    private Boolean isCommentedForCurrentUser(Long reelId, String authUserId){
        return commentRepository .existsByPostIdAndAuthUserIdAndStatusTrue(reelId, authUserId);
    }

    private Boolean isSharedForCurrentUser(Long reelId, String authUserId){
        return shareRepository.existsByHighlights_IdAndUserNameAndStatusTrue(reelId, authUserId);
    }

    private ImageType getImageType(PrimaryUserDetails primaryUserDetails) {
        log.info("LOG :: registrationType : {}", primaryUserDetails.getRegistrationType());

        // Use the registrationType to decide the ImageType with reduced conditions
        return (primaryUserDetails.getRegistrationType() != null && primaryUserDetails.getRegistrationType().equals(REGISTRATION_TYPE_CLUB))
                ? ImageType.CLUB_LOGO
                : ImageType.PROFILE_IMAGE;
    }

    private Sport getSport(PrimaryUserDetails primaryUserDetails) {
        if (primaryUserDetails.getRegistrationType() == null) {
            return primaryUserDetails.getPrimarySport();
        }

        // Use simpler conditional checks to return the appropriate sport
        return switch (primaryUserDetails.getRegistrationType()) {
            case REGISTRATION_TYPE_CLUB -> primaryUserDetails.getClubSport();
            case REGISTRATION_TYPE_FAN -> primaryUserDetails.getFavSport();
            default -> primaryUserDetails.getPrimarySport();
        };
    }

    public void updateQueues(ReelRequest reelsRequestDto, GetReelsDto userRequestDto, CommonResponse commonResponse) {
        reelsFeedRetrieveService.getReelIdsByUserDetails(reelsRequestDto)
                .flatMap(temp -> {
                    if (temp == null || temp.isEmpty()) {
                        log.info("LOG :: database has no data for fill the queue for this user : {}", userRequestDto.getAuthUserId());
                        return Mono.empty();
                    }
                    temp.forEach(id -> redisQueueService.leftPush(userRequestDto.getAuthUserId(), id.toString()));
                    return Mono.empty();
                })
                .onErrorResume(e -> {
                    log.error("Error occurred while processing request", e);
                    return errorOccurredMsg(commonResponse, "Error occurred while getting data from the user service", e.getMessage());
                })
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe();
    }

    private void saveSeenReelsIdsForUser(List<Long> ids, String authUserId) {
        // Fetch the PredictionHistory for the user or initialize a new one if not found
        ReelsHistory predictionHistory = reelsHistoryRepository.findById(authUserId)
                .orElseGet(() -> ReelsHistory.builder()
                        .authUserId(authUserId)
                        .reelsId(new ArrayList<>())  // Initialize reelsId with an empty ArrayList
                        .build());

        // Initialize reelsId if it's null (fallback for cases where the list wasn't initialized)
        List<Long> reelsId = predictionHistory.getReelsId();
        if (reelsId == null) {
            reelsId = new ArrayList<>();
            predictionHistory.setReelsId(reelsId);
        }

        // Add the new IDs to the list and save the entity
        reelsId.addAll(ids);
        reelsHistoryRepository.save(predictionHistory);
    }

    @Override
    public Mono<CommonResponse> getReelsForUser(GetReelsDto userRequestDto, Principal principal, String token) {
        Integer pageSize = userRequestDto.getNoOfPosts();
        log.info("LOG :: GetReelsForUser authUserId  : {}",userRequestDto.getAuthUserId());
        Set<HighlightsDto> predictionDtoList = new LinkedHashSet<>();
        return popAndRefill(pageSize, userRequestDto, principal, token, predictionDtoList);
    }

    public Mono<Void> refillQueue(int pageSize, GetReelsDto userRequestDto, Principal principal) {
        ReelRequest reelsRequestDto = createReelsRequest(userRequestDto, pageSize, principal);
        log.info("LOG:: refillQueue reelsRequestDto : {}", reelsRequestDto);
        return updateQueueWhenEmpty(reelsRequestDto, userRequestDto)
                .subscribeOn(Schedulers.boundedElastic()); // Runs on a separate thread
    }

    public Mono<CommonResponse> popAndRefill(int pageSize, GetReelsDto userRequestDto, Principal principal, String token,
                                             Set<HighlightsDto> feedResponseDtoList) {
        Long queueSize = redisQueueService.sizeOfQueue(userRequestDto.getAuthUserId());
        log.info("LOG :: GetReelsForUser queueSize  : {}",queueSize);
        if (queueSize > pageSize) {
            log.info("LOG:: queueSize is greater than pageSize, no refill needed. queueSize: {}, pageSize: {}", queueSize, pageSize);
            // Directly process the queue if no refill is needed
            return processQueue(pageSize, userRequestDto, token, feedResponseDtoList, principal)
                    .publishOn(Schedulers.boundedElastic())
                    .doOnTerminate(() -> {
                        int refillSize = (queueSize > 99 || (queueSize - pageSize) >= 100) ? 0 : 100 - (int) (queueSize - pageSize);
                        log.info("LOG:: Refill size calculated: {}", refillSize);
                        if (refillSize > 0) {
                            refillQueue(refillSize, userRequestDto, principal)
                                    .subscribe(); // Refill the queue asynchronously
                        }
                    });
        } else {
            // Refill the queue and then process it
            return refillQueue((int) (110 - queueSize), userRequestDto, principal)
                    .then(Mono.defer(() -> processQueue(pageSize, userRequestDto, token, feedResponseDtoList, principal)));
        }
    }

    private List<Long> getLast10FeedQueues(String authUserId, int pageSize) {
        // Retrieve the FeedHistory object for the given authUserId
        ReelsHistory feedHistory = reelsHistoryRepository.findById(authUserId).orElse(null);

        if (feedHistory == null || feedHistory.getReelsId() == null || feedHistory.getReelsId().isEmpty()) {
            // Return an empty list if no feed history is found
            return Collections.emptyList();
        }

        List<Long> feedSeens = feedHistory.getReelsId();
        int totalFeeds = feedSeens.size();

        // Calculate the starting index for the last pageSize items
        int startIndex = Math.max(totalFeeds - pageSize, 0);

        // Return the sublist containing the last pageSize items
        return feedSeens.subList(startIndex, totalFeeds);
    }

    private List<Long> filterPoppedIds(List<String> poppedIds, List<Long> last10FeedQueues) {
        // Convert valid poppedIds to Long and remove elements present in the last10FeedQueues
        return poppedIds.stream()
                .map(Long::valueOf) // Convert String to Long
                .filter(popped -> !last10FeedQueues.contains(popped)) // Remove elements present in last10FeedQueues
                .toList();
    }

    public Mono<CommonResponse> processQueue(int pageSize, GetReelsDto userRequestDto, String token,
                                             Set<HighlightsDto> predictionDtoList, Principal principal) {
        log.info("LOG:: processQueue called with pageSize: {}, userRequestDto: {}", pageSize, userRequestDto);
        // Prepare the result queue
        List<Long> postIds = new ArrayList<>();

        // Pop elements up to the page size
        long remaining = pageSize;
        while (remaining > 0) {
            List<String> poppedIds = redisQueueService.rightPop(userRequestDto.getAuthUserId(), remaining);
            log.info("LOG:: poppedIds : {}", poppedIds);

            if (poppedIds.isEmpty()) {
                break; // No more elements to pop
            }

            List<Long> last10FeedQueues = getLast10FeedQueues(userRequestDto.getAuthUserId(), pageSize);
            List<Long> feedQueues = filterPoppedIds(poppedIds, last10FeedQueues);
            log.info("LOG:: feedQueues after filter: {}", feedQueues);
            postIds.addAll(feedQueues);

            remaining = (long) pageSize - postIds.size();
        }
        log.info("LOG:: postIds after popping: {}", postIds);

        if(postIds.isEmpty()) {
            log.info("LOG:: reel IDs are empty; stopping further processing.");
            return retrievedSuccess(new CommonResponse(), predictionDtoList);
        }

        // Process the reels with the postIds and get a Mono<List<PredictionDto>>
        return processReels(new CommonResponse(), userRequestDto, token, postIds, principal)
                .flatMap(predictionDtos -> {
                    // Add the fetched PredictionDtos to the predictionDtoList
                    predictionDtoList.addAll(predictionDtos);

                    // Refill the queue again if it's below the page size
                    if (predictionDtoList.size() < pageSize) {
                        log.info("LOG:: prediction DTOs size : {}",predictionDtoList.size());
                        return popAndRefill(pageSize - predictionDtoList.size(), userRequestDto, principal, token, predictionDtoList);
                    } else {
                        // Return the final response once the required pageSize is met
                        return retrievedSuccess(new CommonResponse(), predictionDtoList.stream()
                                .sorted(Comparator.comparingLong(HighlightsDto::getCreatedAt).reversed())
                                .toList());
                    }
                })
                .onErrorResume(e -> {
                    log.error("Error occurred while processing reels", e);
                    return Mono.just(new CommonResponse());
                });
    }

    public Mono<List<HighlightsDto>> processReels(CommonResponse commonResponse, GetReelsDto userRequestDto, String token,
                                                  List<Long> reelIds, Principal principal) {
        log.info("LOG:: processReels called with reelIds: {}, userRequestDto: {}", reelIds, userRequestDto);
        ReelStatusRequest getReelsRequestDto = ReelStatusRequest.builder()
                .reelIds(reelIds)
                .authUserId(userRequestDto.getAuthUserId())
                .build();

        return reelsFeedRetrieveService.checkReelsStatus(getReelsRequestDto)
                .flatMap(highlights -> {
                    Set<String> userIds = highlights.stream()
                            .map(HighlightModel::getAuthUserId)
                            .collect(Collectors.toSet());

                    // Fetch user details for all distinct user IDs
                    return getHighlightsWithUserDetails(userIds, token, highlights, userRequestDto);
                })
                .doOnSuccess(predictionDtos -> {
                    log.info("predictionDtos: {}", predictionDtos);

                    // Execute this block in a background thread
                    CompletableFuture.runAsync(() -> {
                                List<Long> ids = predictionDtos.stream()
                                        .map(HighlightsDto::getId)
                                        .toList();

                                // Save seen reels and update queues
                                saveSeenReelsIdsForUser(ids, userRequestDto.getAuthUserId());
                                log.info("LOG:: userRequestDto in  processReels: {}", userRequestDto);
                                updateQueues(createReelsRequest(userRequestDto, 0, principal), userRequestDto, commonResponse);
                            });
                })
                .onErrorResume(e -> {
                    log.error("Error occurred while processing reels info", e);
                    return Mono.just(new ArrayList<>()); // Return an empty list in case of error
                });
    }

    public Mono<List<HighlightsDto>> getHighlightsWithUserDetails(Set<String> userIds, String token, List<HighlightModel> highlights,
                                                                  GetReelsDto userRequestDto) {
        return userService.getUsersDetailsFromUserService(userIds, token)
                .flatMap(userDetailsMap -> {
                    List<HighlightsDto> dtoList = highlights.stream()
                            .map(highlight -> {
                                PrimaryUserDetails userDetails = userDetailsMap.get(highlight.getAuthUserId());
                                return (userDetails != null) ? convertToHighlightsDto(userDetails, userRequestDto.getAuthUserId(), highlight) : null;
                            })
                            .filter(Objects::nonNull)
                            .filter(predictionDto -> predictionDto.getAuthUserId() != null) // Remove invalid PredictionDto
                            .toList();

                    return Mono.just(dtoList);
                });
    }

    @Override
    public Mono<CommonResponse> addReelsInQueues(AddRequestDto highlightRequestDto, Principal principal) {
        log.info("LOG:: calling addReelsInQueues : {}", highlightRequestDto);
        CommonResponse commonResponse = new CommonResponse();

        // First, check if the current user's HighlightStorage exists or needs to be created
        return Mono.fromCallable(() ->
                        reelStorageRepository.findByAuthUserId(principal.getName())
                                .orElseGet(() -> reelStorageRepository.save(HighlightStorage.builder()
                                        .authUserId(principal.getName())
                                        .build()))
                )
                .subscribeOn(Schedulers.boundedElastic())  // Perform repository operations on a separate thread
                .flatMap(highlightStorage1 -> {

                    highlightRequestDto.getIds().forEach(s -> redisQueueService.rightPush("DEFAULT_REELS", s));

                    // Fetch all highlight storages
                    return Mono.fromCallable(this::getHighlightStorage)
                            .flatMap(auth -> {

                                // For public posts, add to all user's highlight storages
                                auth.forEach(highlightStorage ->
                                        highlightRequestDto.getIds().forEach(s ->
                                                redisQueueService.rightPush(highlightStorage.getAuthUserId(), s)));
                                return Mono.just(auth);
                            })
                            .then(dataIsSaved(commonResponse, "reels are updated in queues", ""))
                            .onErrorResume(exceptions -> errorOccurredMsg(commonResponse, "Error occurred while updating the queues", exceptions.getMessage()));

                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private List<HighlightStorage> getHighlightStorage(){
        Iterable<HighlightStorage> iterable = reelStorageRepository.findAll();
        List<HighlightStorage> reels = new ArrayList<>();
        iterable.forEach(reels::add);
        return reels;
    }

}

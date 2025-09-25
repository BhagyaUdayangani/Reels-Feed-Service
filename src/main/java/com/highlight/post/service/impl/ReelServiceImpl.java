package com.highlight.post.service.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.config.kafka.KafkaProducer;
import com.highlight.post.dto.*;
import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.entity.cascaded_tables.Like;
import com.highlight.post.entity.cascaded_tables.Share;
import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import com.highlight.post.entity.primary_user_data.cascadetables.UserImages;
import com.highlight.post.entity.request.*;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.request.CreateReelsDto;
import com.highlight.post.entity.request.LikeRequest;
import com.highlight.post.entity.request.queue.AddRequestDto;
import com.highlight.post.entity.request.queue.GetReelsDto;
import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.entity.response.MetaData;
import com.highlight.post.enums.*;
import com.highlight.post.enums.notification.PushNotificationType;
import com.highlight.post.exceptions.CustomIllegalArgumentException;
import com.highlight.post.exceptions.ProcessingException;
import com.highlight.post.repository.*;
import com.highlight.post.service.*;
import com.highlight.post.util.SubMethods;
import com.spordee.user.dto.request.PostCount;
import com.spordee.user.entity.notification.FollowersDto;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import reactor.util.function.Tuples;

import static com.highlight.post.enums.RegistrationType.REGISTRATION_TYPE_CLUB;
import static com.highlight.post.enums.RegistrationType.REGISTRATION_TYPE_FAN;
import static com.highlight.post.util.DateTimeUtility.getCurrentTimeInSec;
import static com.highlight.post.util.DefaultCommonResponse.*;

import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class ReelServiceImpl implements ReelService {

    private final SubMethods subMethods;
    private final ReelsRepository reelsRepository;
    private final WebClient postQueueWebClient;
    private final LikeRepository likeRepository;
    private final ReelFeedService reelFeedService;
    private final ShareRepository shareRepository;
    private final NotificationService notificationService;
    private final ActionRepository actionRepository;
    private final CommentRepository commentRepository;
    private final KafkaProducer kafkaProducer;
    private final ContentModerationService contentModerationService;
    private final ReelsQueueService reelsQueueService;
    private final UserService userService;
    private final AdminService adminService;

    public ReelServiceImpl(SubMethods subMethods, ReelsRepository reelsRepository, @Qualifier("postQueueWebClient") WebClient postQueueWebClient,
                           LikeRepository likeRepository, ReelFeedService reelFeedService, ShareRepository shareRepository,
                           NotificationService notificationService, ActionRepository actionRepository, CommentRepository commentRepository,
                           KafkaProducer kafkaProducer, ContentModerationService contentModerationService, ReelsQueueService reelsQueueService,
                           UserService userService, AdminService adminService) {
        this.subMethods = subMethods;
        this.reelsRepository = reelsRepository;
        this.postQueueWebClient = postQueueWebClient;
        this.likeRepository = likeRepository;
        this.reelFeedService = reelFeedService;
        this.shareRepository = shareRepository;
        this.notificationService = notificationService;
        this.actionRepository = actionRepository;
        this.commentRepository = commentRepository;
        this.kafkaProducer = kafkaProducer;
        this.contentModerationService = contentModerationService;
        this.reelsQueueService = reelsQueueService;
        this.userService = userService;
        this.adminService = adminService;
    }

    @Value("${post.queue.service.method.add}")
    private String postQueueUrl;

    @Value("${reels.size.for.premium.user}")
    private Integer premiumUserReelsSize;

    @Value("${reels.size.for.normal.user}")
    private Integer normalUserReelsSize;

    public Mono<PrimaryUserDetails> getUserDetailsFromUserService(String authUserId) {
        return userService.fetchUserData(authUserId);
    }

    private Optional<Highlights> getHighlightsByAuthUserIdAndId(String authUserId, Long id){
        return reelsRepository.findByAuthUserIdAndIdAndFlaggedFalse(authUserId, id);
    }

    private Highlights saveHighlightReels(Highlights highlights) {
        return reelsRepository.save(highlights);
    }

    private boolean checkReelsLimit(String authUserId, boolean isPremium, Highlights highlights, int size) {
        // Get the current reel count, defaulting to 0 if null
        long currentCount = reelsRepository.countByAuthUserIdAndReferenceReelIsNullAndStatus(authUserId, true);
        currentCount += size; // Add the new reels' size

        // Check if limits are bypassed due to the presence of a reference reel
        if (highlights != null) {
            return true;
        }

        // Determine if the user can save based on premium status and size limits
        int maxSize = isPremium ? premiumUserReelsSize : normalUserReelsSize;
        return currentCount <= maxSize;
    }

    private Like deleteLikesByPostIdAndUserId(Long reelId, String authUserId) {
        return likeRepository.findByHighlights_IdAndUserName(reelId, authUserId)
                .orElseGet(() -> {
                    log.warn("LOG:: No like found for reelId: {} and userId: {}", reelId, authUserId);
                    return new Like();  // Return empty Like if no match is found
                });
    }

    private Like saveAllLikes(Like like) {
        try {
            return likeRepository.save(like);
        } catch (Exception e) {
            log.error("LOG:: Error saving all likes: {}", e.getMessage());
            throw new ProcessingException("Error saving all likes: " + e.getMessage());
        }
    }

    private Long getCommentCountForPost(Long postId, String authUserId){
        log.info("LOG :: getCommentCountForPost postId: {}", postId);

        Long commentCount = commentRepository.countByPostIdAndStatus(postId, true, authUserId);
        log.info("LOG :: commentCount : {}", commentCount);
        return commentCount != null ? commentCount : 0L;
    }

    public Mono<Like> createLike(LikeRequest likeRequest, String authUserId, Principal principal) {
        return Mono.fromCallable(() -> {
                    Like existingLike = deleteLikesByPostIdAndUserId(likeRequest.getId(), authUserId);
                    boolean isUnlike = existingLike.getUserName() == null || existingLike.getLikeTypes().isEmpty();

                    if (existingLike.getUserName() == null) {
                        createNewLike(likeRequest, existingLike, authUserId);
                    } else {
                        existingLike.setUpdatedAt(getCurrentTimeInSec());
                    }

                    log.info("LOG :: likes from request: {}", likeRequest);
                    log.info("LOG :: existing Like: {}", existingLike.getLikeTypes());

                    existingLike.setLikeTypes(likeRequest.getLikes());
                    existingLike.setStatus(!likeRequest.getLikes().isEmpty()); // Set status based on like types

                    Like savedLike = saveAllLikes(existingLike);
                    log.info("LOG:: like {}", savedLike);
                    return Tuples.of(isUnlike, savedLike);
                })
                .flatMap(tuple -> {
                    boolean isUnlike = tuple.getT1();
                    Like savedLike = tuple.getT2();
                    // Trigger notification in the background
                    if (!savedLike.getHighlights().getAuthUserId().equals(principal.getName()) && !savedLike.getLikeTypes().isEmpty()) {
                        return getUserDetailsFromUserService(principal.getName())
                                .flatMap(primaryUserDetails -> {
                                    // Send notification asynchronously
                                    Mono.fromRunnable(() -> {
                                        log.info("LOG:: saved like {}", savedLike);
                                        if (isUnlike) {
                                            log.info("LOG :: LIKE REELS reference : {}",savedLike.getHighlights().getReferencePost());
                                            if(savedLike.getHighlights().getReferencePost() != null){
                                                notificationService.sendLikeNotification(
                                                        PushNotificationType.LIKE_SHARED_POST,
                                                        savedLike.getHighlights().getAuthUserId(),
                                                        primaryUserDetails.getFullName(),
                                                        ContentType.REELS,
                                                        primaryUserDetails.getAuthUserId(),
                                                        savedLike.getHighlights().getId()
                                                );
                                            }else {
                                                notificationService.sendLikeNotification(
                                                        PushNotificationType.LIKE,
                                                        savedLike.getHighlights().getAuthUserId(),
                                                        primaryUserDetails.getFullName(),
                                                        ContentType.REELS,
                                                        primaryUserDetails.getAuthUserId(),
                                                        savedLike.getHighlights().getId()
                                                );
                                            }
                                        }
                                    }).subscribeOn(Schedulers.boundedElastic()).subscribe();
                                    return Mono.just(savedLike); // Return savedLike immediately
                                })
                                .onErrorResume(e -> {
                                    log.error("LOG:: Error processing notification", e);
                                    return Mono.just(savedLike); // Fall back to returning savedLike if notification fails
                                });
                    }
                    return Mono.just(savedLike); // Return savedLike immediately if no notification needs to be sent
                })
                .doOnError(e -> log.error("LOG:: Error processing like payload: {}", e.getMessage()))
                .onErrorResume(e -> Mono.error(new ProcessingException("Error processing like payload: " + e.getMessage())));
    }

    private void createNewLike(LikeRequest likeRequest, Like existingLike, String authUserId) {
        reelsRepository.findById(likeRequest.getId()).ifPresent(highlights -> {
            existingLike.setUserName(authUserId);
            existingLike.setHighlights(highlights);
            existingLike.setCreatedAt(getCurrentTimeInSec());
        });
    }

    private List<Highlights> getReelById(List<Long> reelId) {
        return reelsRepository.findAllById(reelId);
    }

    @Override
    public Mono<CommonResponse> likeReels(LikeRequestDto likeRequestDto, Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();

        return Flux.fromIterable(likeRequestDto.getLikes())
                .flatMap(likeRequest -> createLike(likeRequest, likeRequestDto.getUserName(), principal)
                        .flatMap(savedLike ->
                                reelFeedService.processLikeWeight(likeRequest, likeRequestDto.getUserName(), likeRequestDto.getUserType())
                                        .thenReturn(savedLike)
                        )
                )
                .collectList()
                .flatMap(savedLikes -> {
                    if (savedLikes == null || savedLikes.isEmpty()) {
                        return saveSuccessfulMsg(commonResponse, "Likes updated successfully!", new ArrayList<>());
                    }

                    List<Long> ids = savedLikes.stream()
                            .map(like -> like.getHighlights().getId())
                            .toList();

                    return convertPrimaryUserDetailsAndReels(principal, getReelById(ids), false, token)
                            .flatMap(predictionDtoList -> saveSuccessfulMsg(commonResponse, "Likes updated successfully!", predictionDtoList))
                            .onErrorResume(e -> handleError(commonResponse, "Error occurred while converting to prediction dto", e));
                })
                .onErrorResume(e -> handleError(commonResponse, "Error occurred while liking prediction", e));
    }

    // Refactor the error handling into a separate method for consistency
    private Mono<CommonResponse> handleError(CommonResponse commonResponse, String message, Throwable e) {
        log.error(message, e);
        return errorOccurredMsg(commonResponse, message, e.getMessage());
    }

    public Mono<List<HighlightsDto>> convertPrimaryUserDetailsAndReels(
            Principal principal, List<Highlights> reels, Boolean isNew, String token) {

        // Collect unique authUserIds from reels
        Set<String> authUserIds = reels.stream()
                .map(Highlights::getAuthUserId)
                .collect(Collectors.toSet());

        if (authUserIds.isEmpty()) {
            log.info("LOG:: authUserIds are empty");
            return Mono.just(new ArrayList<>());
        }

        // Fetch user details in bulk using getUsersByIds
        return userService.getUsersDetailsFromUserService(authUserIds, token)
                .flatMapMany(userDetailsMap ->
                        Flux.fromIterable(reels)
                                .flatMap(reel -> {
                                    PrimaryUserDetails userDetails = userDetailsMap.get(reel.getAuthUserId());
                                    if (userDetails != null) {
                                        return Mono.just(convertReelsToDtoForAll(reel, userDetails, principal, isNew));
                                    } else {
                                        log.warn("LOG:: No user details found for authUserId: {}", reel.getAuthUserId());
                                        return Mono.empty(); // Handle missing user details
                                    }
                                })
                )
                .collectList()
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> actionReels(ActionRequestDto actionPayload) {
        CommonResponse commonResponse = new CommonResponse();
        log.info("LOG:: Processing Action message: {} ", actionPayload);

        if (actionPayload == null) {
            return Mono.error(new CustomIllegalArgumentException("Action Payload cannot be null"));
        }

        Highlights reel = Highlights.builder().id(actionPayload.getId()).flagged(false).build();
        Action newAction = generateActionObj(actionPayload, reel, actionPayload.getAuthUserId());

        return fetchActionAsync(reel, actionPayload.getAuthUserId(), actionPayload.getActionType())
                .switchIfEmpty(Mono.defer(() -> Mono.just(newAction)))
                .flatMap(existingAction -> {
                    if (existingAction.getId() != null) {
                        newAction.setId(existingAction.getId());
                        newAction.setCreatedAt(existingAction.getCreatedAt());
                    }
                    return saveAction(newAction).flatMap(savedAction -> {
                        log.info("LOG:: Action saved: {}", savedAction);
                        if (savedAction.getActionType().equals(ActionType.REPORT)) {
                            // Run report creation in the background
                            Mono.fromRunnable(() -> {
                                Optional<Highlights> highlightsOptional = reelsRepository.findById(reel.getId());
                                highlightsOptional.ifPresent(adminService::createReportDtoForReels);
                            }).subscribeOn(Schedulers.boundedElastic()).subscribe();
                        }
                        return dataIsSaved(commonResponse, "Action saved successfully!", savedAction);
                    });

                })
                .doOnError(e -> log.error("LOG:: Error updating or saving action: {}", e.getMessage()))
                .onErrorResume(e -> Mono.error(new ProcessingException("Error updating or saving action: " + e.getMessage())));
    }

    private Action generateActionObj(ActionRequestDto action, Highlights reel, String authUserId) {
        return Action.builder()
                .id(action.getActionId())
                .highlights(reel)
                .userName(authUserId)
                .actionType(action.getActionType())
                .reportDescription(action.getReportDescription())
                .status(action.getStatus())
                .createdAt(action.getCreatedAt() != null ? action.getCreatedAt() : getCurrentTimeInSec())
                .updatedAt(getCurrentTimeInSec())
                .build();
    }

    private Mono<Action> fetchActionAsync(Highlights reel, String username, ActionType actionType) {
        return Mono.fromCallable(() ->
                        actionRepository.findByHighlightsAndUserNameAndActionType(reel, username, actionType).orElse(null))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<Action> saveAction(Action action) {
        return Mono.fromCallable(() ->
                actionRepository.save(action)).subscribeOn(Schedulers.boundedElastic());
    }


    @Override
    public Mono<CommonResponse> shareReels(ShareRequestDto sharePayload, Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        log.info("LOG:: Processing share object: {}", sharePayload);

        if (sharePayload == null) {
            return Mono.error(new CustomIllegalArgumentException("Share Payload cannot be null"));
        }



        return contentModerationService.checkContentModeration(sharePayload.getCaption())
                .flatMap(checkedContentModeration -> {
                    if (Boolean.FALSE.equals(checkedContentModeration)) {
                        // Proceed to save the post or return an appropriate Mono
                        return sharePost(sharePayload, principal, commonResponse, token);
                    } else {
                        return errorOccurredMsg(commonResponse, "The input text contains flagged content.", sharePayload);
                    }
                });
    }

    public Mono<CommonResponse> sharePost(ShareRequestDto sharePayload, Principal principal, CommonResponse commonResponse, String token) {
        return getReelsById(sharePayload.getId())
                .flatMap(reel -> {
                    Mono<Void> updateWeightMono;
                    Highlights refPost = reel.getReferencePost();

                    if (refPost == null) {
                        refPost = reel;
                        updateWeightMono = Mono.empty();
                    } else {
                        updateWeightMono = reelFeedService.processShareWeight(sharePayload, reel.getAuthUserId());
                    }
                    refPost.setUpdatedAt(getCurrentTimeInSec());
                    return Mono.when(
                            updateOrSaveShare(sharePayload, sharePayload.getAuthUserId(), refPost, principal, reel)
                                    .flatMap(savedShare -> {
                                        List<Highlights> polls = getReelById(Collections.singletonList(savedShare.getHighlights().getId()));
                                        return convertPrimaryUserDetailsAndReels(principal, polls, false, token)
                                                .flatMap(pollsDtoList -> saveSuccessfulMsg(commonResponse, "Share updated successfully!", pollsDtoList))
                                                .onErrorResume(e -> errorOccurredMsg(
                                                        commonResponse,
                                                        "Error occurred while converting to poll dto",
                                                        e.getMessage()
                                                ));
                                    }),
                            updateWeightMono,
                            reelFeedService.processShareWeight(sharePayload, refPost.getAuthUserId())
                    );
                })
                .then(Mono.just(commonResponse))  // Return commonResponse after all operations
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while sharing prediction", e.getMessage()));
    }

    private Mono<Highlights> getReelsById(Long id) {
        return Mono.fromCallable(() -> reelsRepository.findById(id).orElse(null)).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Share> updateOrSaveShare(ShareRequestDto sharePayload, String authUserId,
                                         Highlights reel, Principal principal, Highlights currentReel) {
        log.info("LOG:: Inside the NewsFeedServiceImpl updateOrSaveShare");

        Share share = Share.builder()
                .highlights(reel)
                .userName(authUserId)
                .status(true)
                .createdAt(getCurrentTimeInSec())
                .updatedAt(getCurrentTimeInSec())
                .build();

        Mono<CommonResponse> processTricksMessageMono = Mono.empty();

        if (reel != null) {

            CreateReels createReels = CreateReels.builder()
                    .thumbnailUrl(reel.getThumbnailUrl())
                    .videoUrl(reel.getVideoUrl())
                    .caption(sharePayload.getCaption())
                    .build();

            CreateReelsDto createReelsDto = CreateReelsDto.builder()
                    .reelsList(Collections.singletonList(createReels))
                    .isPremium(false)
                    .refReel(reel)
                    .build();
            createReelsDto.setPostId(currentReel.getId());
            processTricksMessageMono = saveReels(createReelsDto, principal, sharePayload.getToken(), true)
                    .subscribeOn(Schedulers.boundedElastic());
        }

        return processTricksMessageMono.then(
                Mono.fromCallable(() -> shareRepository.save(share))
                        .subscribeOn(Schedulers.boundedElastic())
                        .onErrorResume(Mono::error)
        );
    }

    @Override
    public Mono<CommonResponse> getReels(Pageable pageable, Principal principal,String token) {
        CommonResponse commonResponse = new CommonResponse();
        return getUserDetailsFromUserService(principal.getName())
                .flatMap(response -> {
                    log.info("LOG:: getReels in response {}", response);
                    if (response != null) {
                        GetReelsDto getReelsDto = GetReelsDto.builder()
                                .noOfPosts(pageable.getPageSize())
                                .authUserId(principal.getName())
                                .primaryUserDetails(response)
                                .build();
                        return reelsQueueService.getReelsForUser(getReelsDto, principal, token);
                    }
                    return errorOccurredMsg(commonResponse, "Error occurred while getting reels", "personal details not found");
                })
                .onErrorResume(e -> {
                    log.error("LOG:: Error occurred while processing request", e);
                    return errorOccurredMsg(commonResponse, "Error occurred while getting data from the user service", e.getMessage());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> getPersonalReels(Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        log.info("LOG :: User get Personal reels : {}", principal.getName());

        return Mono.fromCallable(() -> reelsRepository.findByAuthUserIdAndReferencePostIsNullAndStatusAndFlaggedFalse(principal.getName(), true))
                .flatMap(response -> {
                    // If the response is null, return empty data directly
                    if (response == null || response.isEmpty()) {
                        log.info("LOG :: User doesn't have personal reels : {}", principal.getName());
                        commonResponse.setData(new ArrayList<>());
                        commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS, 200, "No personal prediction found"));
                        commonResponse.setStatus(StatusType.STATUS_SUCCESS);
                        return Mono.just(commonResponse);
                    }

                    // Convert and handle successful data retrieval
                    return convertPrimaryUserDetailsAndReels(principal, response, false, token)
                            .flatMap(data-> retrievedSuccess(commonResponse,data))
                            .onErrorResume(exceptions ->
                                    errorOccurredMsg(commonResponse,"error occurred during convertPrimaryUserDetailsAndReels",exceptions));
                })
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while retrieving personal prediction", e.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private List<LikeType> getLikeTypesForCurrentUser(Highlights highlights, Principal principal) {
        return highlights.getLikes().stream()
                .filter(h -> h.getUserName().equals(principal.getName()))
                .flatMap(like -> like.getLikeTypes().stream())
                .toList();
    }

    private long getCountLikesForCurrentReels(Highlights highlights) {
       return highlights.getLikes()
                .stream()
                .filter(Like::getStatus)
                .count();
    }

    private long getCountShareForCurrentReels(Highlights highlights){
        return highlights.getShare()
                .stream()
                .filter(Share::getStatus)
                .count();
    }



    private Mono<List<HighlightsDto>> convertReelsToDto(List<Highlights> highlightsList, Principal principal){

        List<HighlightsDto> result = new ArrayList<>();

        if(highlightsList.isEmpty()){
            return Mono.just(result);
        }

        for(Highlights highlights : highlightsList){

            List<LikeType> likeTypes = getLikeTypesForCurrentUser(highlights, principal);

            long commentCountForPost = getCommentCountForPost(highlights.getId(), principal.getName());

            long likesCount = getCountLikesForCurrentReels(highlights);

            long shareCount = getCountShareForCurrentReels(highlights);

            HighlightsDto highlightsDto = createHighlightsDto(highlights,likeTypes,likesCount, shareCount, commentCountForPost, principal);

            result.add(highlightsDto);

        }

        log.info("LOG :: convertReelsToDto : result : {}", result);
        return Mono.just(result);

    }


    @Override
    public Mono<CommonResponse> getOtherUserReels(UserRequestDto userRequestDto,Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        List<String> list =new ArrayList<>();
        log.info("LOG :: User get other user reels :triggered");
        return Mono.fromCallable(() -> reelsRepository.findByAuthUserIdAndReferencePostIsNullAndStatusAndFlaggedFalse(userRequestDto.getAuthUserId(),true))
                .flatMap(response -> {
                    if(response != null){
                        return convertPrimaryUserDetailsAndReels(principal, response, false, token)
                                .flatMap(data-> retrievedSuccess(commonResponse,data))
                                .onErrorResume(exceptions ->
                                        errorOccurredMsg(commonResponse,"Failed to convert primary user details and reels.",exceptions));
                        }else{
                        log.info("LOG :: User doesnt have other user reels : {}",userRequestDto.getAuthUserId());
                        commonResponse.setData(list);
                    }
                    commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,"other user personal reels retrieved successfully"));
                    commonResponse.setStatus(StatusType.STATUS_SUCCESS);
                    return Mono.just(commonResponse);
                }).onErrorResume(e -> errorOccurredMsg(
                        commonResponse,
                        "Error occurred while RETRIEVED other user personals reels",
                        e.getMessage())).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> getPersonalReelsForProfile(Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        List<String> list =new ArrayList<>();
        log.info("LOG :: User get Personal reels for profile : {}",principal.getName());
        return Mono.fromCallable(() -> reelsRepository.findByAuthUserIdAndStatusAndFlaggedFalse(principal.getName(), true))
                .flatMap(response -> {
                    if(response != null){
                        List<Highlights> filteredReels = response.stream()
                                .filter(reel -> {
                                    if (!reel.getActions().isEmpty()) {
                                        return reel.getActions().stream().anyMatch(action -> !action.getActionType().equals(ActionType.HIDE));
                                    }
                                    return true;
                                })
                                .toList();

                        return convertReelsToDto(filteredReels,principal)
                                .flatMap(data -> {
                                    List<HighlightsDto> sortedData = data.stream()
                                            .sorted(Comparator.comparingLong(HighlightsDto::getCreatedAt).reversed())
                                            .toList();

                                    return retrievedSuccess(commonResponse, sortedData);
                                })
                                .onErrorResume(exceptions -> errorOccurredMsg(commonResponse, "Error occurred while converting primary user details and prediction", exceptions));
                    }else{
                        log.info("LOG :: User doesnt have personal reels for profile : {}",principal.getName());
                        commonResponse.setData(list);
                    }
                    commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,"personal reels retrieved successfully"));
                    commonResponse.setStatus(StatusType.STATUS_SUCCESS);
                    return Mono.just(commonResponse);
                }).onErrorResume(e -> errorOccurredMsg(
                        commonResponse,
                        "Error occurred while RETRIEVED personals reels",
                        e.getMessage())).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> getOtherUserReelsForProfile(UserRequestDto userRequestDto,Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        List<String> list =new ArrayList<>();
        log.info("LOG :: User get other user reels for profile :triggered");
        return Mono.fromCallable(() -> reelsRepository.findByAuthUserIdAndStatusAndFlaggedFalse(userRequestDto.getAuthUserId(),true))
                .flatMap(response -> {
                    if(response != null){
                        List<Highlights> filteredReels = response.stream()
                                .filter(reel -> {
                                    if (!reel.getActions().isEmpty()) {
                                        return reel.getActions().stream().anyMatch(action -> !action.getActionType().equals(ActionType.HIDE));
                                    }
                                    return true;
                                })
                                .toList();
                        commonResponse.setData(filteredReels);
                        Set<Long> postIds = filteredReels.stream().map(Highlights::getId).collect(Collectors.toSet());
                        reelFeedService.processImpressionMessage(postIds, principal.getName());
                        return convertReelsToDto(response,principal)
                                .flatMap(data -> {
                                    List<HighlightsDto> sortedData = data.stream()
                                            .sorted(Comparator.comparingLong(HighlightsDto::getCreatedAt).reversed())
                                            .toList();

                                    return retrievedSuccess(commonResponse, sortedData);
                                });
                    }else{
                        log.info("LOG :: User doesnt have other user reels for profile : {}",userRequestDto.getAuthUserId());
                        commonResponse.setData(list);
                    }
                    commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,200,"other user personal reels retrieved successfully"));
                    commonResponse.setStatus(StatusType.STATUS_SUCCESS);
                    return Mono.just(commonResponse);
                }).onErrorResume(e -> errorOccurredMsg(
                        commonResponse,
                        "Error occurred while RETRIEVED other user personals reels",
                        e.getMessage())).subscribeOn(Schedulers.boundedElastic());
    }

    private List<Highlights> findHighlightsByAuthUserIdAndStatus(String authUserId) {
        return reelsRepository.findByAuthUserIdAndReferencePostIsNullAndStatusAndFlaggedFalse(authUserId, true);
    }

    private void deleteReel(Highlights highlights){
        highlights.setStatus(false);
        highlights.setUpdatedAt(getCurrentTimeInSec());
        reelsRepository.save(highlights);
        PostCount postCount =  PostCount.builder()
                .authUserId(highlights.getAuthUserId())
                .imageCount(-1L)
                .build();
        log.info("LOG :: videoCount in postCount for reel when deleting: {}", postCount);
        kafkaProducer.sendPostCount(postCount);
        kafkaProducer.sendDeletePost(highlights.getId());
    }

    @Override
    public Mono<CommonResponse> deleteReels(DeleteRequestDto deleteRequestDto, Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        log.info("LOG:: Processing deleteReelMessage: {}", deleteRequestDto);
        if (deleteRequestDto == null) {
            return Mono.error(new CustomIllegalArgumentException("DeleteRequestDto cannot be null"));
        }

        return  Mono.fromCallable(()-> reelsRepository.findById(deleteRequestDto.getId()))
                .flatMap(reels -> reels.map(highlights -> {
                    deleteReel(highlights);

                    if (highlights.getSharedPost() != null) {
                        highlights.getSharedPost().forEach(this::deleteReel); // Delete each shared reels
                    }

                    // Fetch updated reels for the principal
                    return convertPrimaryUserDetailsAndReels(principal, findHighlightsByAuthUserIdAndStatus(principal.getName()), false, token)
                            .flatMap(data -> retrievedSuccess(commonResponse, data))
                            .onErrorResume(ex ->
                                    errorOccurredMsg(commonResponse, "Error occurred while converting primary user details and prediction", ex));
                }).orElseGet(() -> errorOccurredMsg(commonResponse, "Highlight Reels not found", "Highlight Reels not found")))
                .onErrorResume(ex -> errorOccurredMsg(commonResponse, "Error occurred while deleting reels", ex))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Highlights convertToHighlight(String userName, CreateReels createReels, Highlights highlights) {

        return  Highlights
                .builder()
                .authUserId(userName)
                .likes(new HashSet<>())
                .actions(new HashSet<>())
                .createdAt(getCurrentTimeInSec())
                .share(new HashSet<>())
                .videoUrl(createReels.getVideoUrl())
                .thumbnailUrl(createReels.getThumbnailUrl())
                .caption(createReels.getCaption())
                .status(true)
                .flagged(false)
                .referencePost(highlights)
                .build();
    }

    public Mono<CommonResponse> callPostServiceForAdd(String token, PostDto postDto) {
        log.info("LOG :: Calling the post queue service");
        return postQueueWebClient.post()
                .uri(postQueueUrl)
                .header(HttpHeaders.AUTHORIZATION, token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(postDto))
                .retrieve()
                .bodyToMono(CommonResponse.class)
                .flatMap(res -> {
                    if (res != null) {
                        log.info("LOG  :: Post Queues updated API called from post service");
                        return Mono.just(res);
                    }
                    return Mono.error(new RuntimeException("User details not found"));
                })
                .onErrorResume(e -> {
                    log.error("LOG:: Error occurred while fetching user details", e);
                    return Mono.error(new RuntimeException("Error occurred while fetching user details", e));
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private UserDetails convertPrimaryUserDetailsToUserDetails(PrimaryUserDetails primaryUserDetails){
        // Default values
        String reelUrl;
        Sport tempSport;

        // Determine filter criteria and sport based on a registration type
        ImageType reelType;
        if (primaryUserDetails.getRegistrationType().equals(REGISTRATION_TYPE_CLUB)) {
            reelType = ImageType.CLUB_LOGO;
            tempSport = primaryUserDetails.getClubSport();
        } else {
            reelType = ImageType.PROFILE_IMAGE;
            if (primaryUserDetails.getRegistrationType().equals(REGISTRATION_TYPE_FAN)) {
                tempSport = primaryUserDetails.getFavSport();
            } else {
                tempSport = primaryUserDetails.getPrimarySport();
            }
        }

        // Find the first matching reel, if any
        reelUrl = primaryUserDetails.getUserImage().stream()
                .filter(userReels -> userReels.getImageType().equals(reelType))
                .map(UserImages::getImageUrl)
                .findFirst()
                .orElse("");  // Use empty string if no match

        return UserDetails.builder()
                .authUserId(primaryUserDetails.getAuthUserId())
                .sport(tempSport)
                .premium(primaryUserDetails.isPremium())
                .verified(primaryUserDetails.isVerified())
                .role(!primaryUserDetails.getRoles().isEmpty() ? primaryUserDetails.getRoles().get(0) : "")
                .profileImageUrl(reelUrl)
                .fullName(primaryUserDetails.getFullName())
                .build();
    }

    private HighlightsDto convertReelsToDtoForAll(Highlights highlights, PrimaryUserDetails primaryUserDetails, Principal principal, Boolean isNew){
        UserDetails userDetails = convertPrimaryUserDetailsToUserDetails(primaryUserDetails);

        if (isNew) {
            return createHighlightsDto(highlights, userDetails, Collections.emptyList(), 0, 0, 0, principal);
        }

        List<LikeType> likeTypes = getLikeTypesForCurrentUser(highlights, principal);

        long commentCountForPost = getCommentCountForPost(highlights.getId(), principal.getName());

        long likesCount = getCountLikesForCurrentReels(highlights);

        long sharesCount = getCountShareForCurrentReels(highlights);

        return createHighlightsDto(highlights, userDetails, likeTypes, likesCount, sharesCount, commentCountForPost, principal);
    }

    private HighlightsDto createHighlightsDto(Highlights highlights,
                                              UserDetails userDetails,
                                              List<LikeType> likeTypes,
                                              long likeCount,
                                              long shareCount,
                                              long commentCount,
                                              Principal principal){
        return HighlightsDto
                .builder()
                .id(highlights.getId())
                .authUserId(highlights.getAuthUserId())
                .sport(userDetails.getSport())
                .premium(userDetails.getPremium())
                .verified(userDetails.getVerified())
                .role(userDetails.getRole())
                .likes(likeTypes)
                .referenceId(highlights.getReferencePost() == null ? 0 :  highlights.getReferencePost().getId())
                .referencePost(highlights.getReferencePost())
                .caption(highlights.getCaption())
                .fullName(userDetails.getFullName())
                .createdAt(highlights.getCreatedAt())
                .profileImageUrl(userDetails.getProfileImageUrl())
                .status(!highlights.getFlagged() && highlights.getStatus())
                .videoUrl(highlights.getVideoUrl())
                .thumbnailUrl(highlights.getThumbnailUrl())
                .likesCount(likeCount)
                .shareCount(shareCount)
                .commentsCount(commentCount)
                .isPin(highlights.getIsPin())
                .updatedAt(highlights.getUpdatedAt())
                .isShared(isSharedForCurrentUser(highlights.getId(), principal.getName()))
                .isCommented(isCommentedForCurrentUser(highlights.getId(), principal.getName()))
                .build();
    }

    private HighlightsDto createHighlightsDto(Highlights highlights,
                                              List<LikeType> likeTypes, long likeCount, long shareCount, long commentCount, Principal principal){
        return HighlightsDto
                .builder()
                .id(highlights.getId())
                .authUserId(highlights.getAuthUserId())
                .likes(likeTypes)
                .referenceId(highlights.getReferencePost() == null ? 0 :  highlights.getReferencePost().getId())
                .referencePost(highlights.getReferencePost())
                .caption(highlights.getCaption())
                .createdAt(highlights.getCreatedAt())
                .status(!highlights.getFlagged() && highlights.getStatus())
                .videoUrl(highlights.getVideoUrl())
                .thumbnailUrl(highlights.getThumbnailUrl())
                .likesCount(likeCount)
                .shareCount(shareCount)
                .commentsCount(commentCount)
                .isPin(highlights.getIsPin())
                .updatedAt(highlights.getUpdatedAt())
                .isCommented(isCommentedForCurrentUser(highlights.getId(), principal.getName()))
                .isShared(isSharedForCurrentUser(highlights.getId(), principal.getName()))
                .build();
    }

    private Boolean isCommentedForCurrentUser(Long reelId, String authUserId){
        return commentRepository.existsByPostIdAndAuthUserIdAndStatusTrue(reelId, authUserId);
    }

    private Boolean isSharedForCurrentUser(Long reelId, String authUserId){
        return shareRepository.existsByHighlights_IdAndUserNameAndStatusTrue(reelId, authUserId);
    }

    public Mono<HighlightsDto> convertPrimaryUserDetailsAndReelsForAll(Principal principal,Highlights highlights){

        return getUserDetailsFromUserService(highlights.getAuthUserId())
                .flatMap(primaryUserDetails -> {
                    HighlightsDto result = convertReelsToDtoForAll(highlights,primaryUserDetails,principal, false);
                    log.info("LOG result:: {}",result);
                    return Mono.just(result);
                })
                .onErrorResume(Mono::error).subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> saveReels(CreateReelsDto createReelsDto, Principal principal, String token, Boolean isShared) {
        CommonResponse commonResponse = new CommonResponse();
        List<String> moderationTexts = new ArrayList<>(); // Collect into an ArrayList

        if (createReelsDto.getReelsList() != null) {
            createReelsDto.getReelsList().forEach(reel -> moderationTexts.add(reel.getCaption()));
        }

        return contentModerationService.checkContentModeration(moderationTexts)
                .flatMap(checkedContentModeration -> {
                    if (Boolean.FALSE.equals(checkedContentModeration)) {
                        // Proceed to save the post or return an appropriate Mono
                        return savePostToDatabase(createReelsDto, principal, token, commonResponse, isShared);
                    } else {
                        return errorOccurredMsg(commonResponse, "The input text contains flagged content.", createReelsDto);
                    }
                });
    }

    public Mono<CommonResponse> savePostToDatabase(CreateReelsDto createReelsDto, Principal principal, String token, CommonResponse commonResponse, Boolean isShared){
        String userName = principal.getName();
        return Mono.fromCallable(() -> checkReelsLimit(userName, createReelsDto.getIsPremium(), createReelsDto.getRefReel(), createReelsDto.getReelsList().size()))
                .flatMap(limitCheck -> {
                    if (!limitCheck) {
                        return errorOccurredMsg(commonResponse, "Cannot save highlight reels due to exceeded limits.", createReelsDto);
                    }
                    log.info("LOG :: User {} is saving reels", userName);

                    List<String> ids = new ArrayList<>();

                    return Flux.fromIterable(createReelsDto.getReelsList())
                            .flatMap(createReel -> saveAndHandleReel(createReel, userName, createReelsDto.getRefReel(), ids))
                            .collectList()
                            .flatMap(savedReels -> processHighlights(userName, commonResponse, principal, token))
                            .doOnSuccess(response -> processPostAndReelServices(createReelsDto, ids, userName, token, principal))
                            .then(Mono.defer(() -> {
                                if (!isShared && !ids.isEmpty()) {
                                    return handleFollowersNotification(userName, Long.valueOf(ids.get(0)));
                                }
                                return Mono.empty();
                            }))
                            .then(Mono.defer(() -> {
                                if (isShared) {
                                    return handleShareNotification(userName,createReelsDto, Long.valueOf(ids.get(0)));
                                }
                                return Mono.empty();
                            }))
                            .thenReturn(commonResponse)
                            .onErrorResume(ex -> errorOccurredMsg(commonResponse, ex.getMessage(), "Error occurred while saving the reels"));
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Highlights findReelById(Long reelId){
        return reelsRepository.findById(reelId).orElse(null);
    }


    private Mono<Void> handleShareNotification(String authUserId, CreateReelsDto createReelsDto, Long saveReelId){
        log.info("LOG :: handleShareNotification createReelsDto : {}", createReelsDto);
        Highlights currentReel = findReelById(createReelsDto.getPostId());
        return getUserDetailsFromUserService(authUserId)
                .flatMap( primaryUserDetails -> {
                    if(!authUserId.equals(currentReel.getAuthUserId())){
                        log.info("LOG :: share notification ::::::");
                        notificationService.sendShareNotification(
                                PushNotificationType.SHARE,
                                currentReel.getAuthUserId(),
                                primaryUserDetails.getFullName(),
                                saveReelId,
                                primaryUserDetails.getAuthUserId());
                        }

                    return Mono.empty();
                })
                .onErrorResume(e ->{
                    log.error("LOG :: Error occurred while handleShareNotification : {}",e.getMessage());
                    return Mono.empty();
                }).then();
    }

    private Mono<Void> handleFollowersNotification(String authUserId, Long postId) {
        return getUserDetailsFromUserService(authUserId)
                .flatMap(userDetails -> {
                    FollowersDto followersDto = FollowersDto.builder()
                            .authUserId(userDetails.getAuthUserId())
                            .postId(postId)
                            .contentType(ContentType.REELS)
                            .exceptAuthUserId(null)
                            .pushNotificationType(PushNotificationType.ADD_POST)
                            .build();

                    return Mono.fromRunnable(() -> kafkaProducer.sendFollowersNewPost(followersDto));
                })
                .doOnSuccess(unused -> log.info("LOG :: Notification for followers has been sent"))
                .onErrorResume(e -> {
                    log.error("LOG :: Error occurred while sending notification for followers: {}", e.getMessage());
                    return Mono.empty();
                }).then();
    }



    private Mono<Void> saveAndHandleReel(CreateReels createReel, String userName, Highlights refReel, List<String> ids) {
        Highlights highlights = convertToHighlight(userName, createReel, refReel);

        return Mono.fromCallable(() -> saveHighlightReels(highlights))
                .doOnNext(savedReel -> ids.add(String.valueOf(savedReel.getId())))
                .doOnNext(savedReel -> sendPostCountAsync(userName))
                .then();
    }

    private void sendPostCountAsync(String userName) {
        Mono.fromRunnable(() -> {
            PostCount postCount = PostCount.builder()
                    .authUserId(userName)
                    .imageCount(1L)
                    .build();
            log.info("LOG :: reelCount in postCount for reel: {}", postCount);
            kafkaProducer.sendPostCount(postCount);
        }).subscribeOn(Schedulers.boundedElastic()).subscribe();
    }

    public Mono<CommonResponse> processHighlights(String userName, CommonResponse commonResponse, Principal principal, String token) {
        return Mono.defer(() -> {
            List<Highlights> reels = findHighlightsByAuthUserIdAndStatus(userName);
            return convertPrimaryUserDetailsAndReels(principal, reels, true, token)
                    .flatMap(data -> dataIsSaved(commonResponse, "Reels", data))
                    .onErrorResume(ex -> errorOccurredMsg(commonResponse, "Error occurred while converting primary user details and reels", ex));
        });
    }

    private void processPostAndReelServices(CreateReelsDto createReelsDto, List<String> ids, String userName, String token, Principal principal) {
        Mono<Void> trickServiceMono = Mono.empty();

        if (createReelsDto.getRefReel() == null) {
            AddRequestDto addRequestDto = AddRequestDto.builder()
                    .userName(userName)
                    .ids(ids)
                    .build();
            log.info("LOG :: Get Ref Reel is null");
            trickServiceMono = reelsQueueService.addReelsInQueues(addRequestDto, principal).then();
        }

        Mono<Void> postServiceMono = Flux.fromIterable(ids)
                .flatMap(id -> {
                    PostDto postDto = PostDto.builder()
                            .postVisibility(PostVisibility.PUBLIC)
                            .authUserId(userName)
                            .contentType(ContentType.REELS)
                            .id(Long.valueOf(id))
                            .build();
                    log.info("LOG :: calling post queue for ID: {}", id);
                    return callPostServiceForAdd(token, postDto);
                })
                .then();

        // Combine and execute the reactive operations
        trickServiceMono
                .then(postServiceMono)
                .doOnError(error -> log.error("Error occurred in processPostAndReelServices: {}", error.getMessage()))
                .subscribeOn(Schedulers.boundedElastic()) // Run in the background
                .subscribe();
    }

    @Override
    public Mono<Map<Long, String>> getReelsByIds(Set<Long> reelIds) {
        log.info("LOG:: Fetching reels by IDs size: {}", reelIds.size());
        if (reelIds.isEmpty()) {
            log.warn("LOG :: Reel IDs set is null or empty");
            return Mono.just(Collections.emptyMap());
        }

        return Mono.fromCallable(() -> reelsRepository.findAllByIdInAndStatusAndReferencePostIsNullAndFlaggedFalse(reelIds.stream().toList(), true).stream()
                        .collect(Collectors.toMap(
                                Highlights::getId,
                                Highlights::getAuthUserId
                        )))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> updateIsPin(IsPinRequest isPinRequest, Principal principal) {
        CommonResponse commonResponse = new CommonResponse();
        return Mono.fromCallable(()->getHighlightsByAuthUserIdAndId(principal.getName(),isPinRequest.getId()))
                .flatMap(optionalHighlights -> {
                    if(optionalHighlights.isPresent()){
                        Highlights highlights = optionalHighlights.get();
                        if(highlights.getAuthUserId().equals(principal.getName())){
                            highlights.setIsPin(isPinRequest.getIsPin());
                            Highlights savedHighlights = saveHighlightReels(highlights);
                            return retrieveData(commonResponse,savedHighlights,"highlight updated successfully");
                        }
                        return errorOccurredMsg(commonResponse,"you can't pin other user's posts", isPinRequest.getId());
                    }
                    return errorOccurredMsg(commonResponse,"HighlightReels is not found", isPinRequest.getId());
                }).onErrorResume(Mono::error)
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> updateReels(UpdateReelsDto updateReelsDto, Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        return Mono.fromCallable(() -> findReelById(updateReelsDto.getId()))
                .flatMap(highlights -> {
                    if(highlights == null){
                        return errorOccurredMsg(commonResponse, "Reel is not available.","Reel is not available.");
                    }

                    Optional.ofNullable(updateReelsDto.getCaption()).ifPresent(highlights::setCaption);
                    highlights.setUpdatedAt(getCurrentTimeInSec());
                    Highlights saved = saveHighlightReels(highlights);
                    log.info("LOG :: after update : {}",saved);
                    return retrieveData(commonResponse,saved,"highlight updated successfully");
                })
                .onErrorResume(e ->{
                    log.error("LOG :: Error occurred while update reels : {}",e.getMessage());
                    return errorOccurredMsg(commonResponse, "Error occurred while update reels", e.getMessage());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private long getLikesCount(Long id){
        return likeRepository.countByHighlights_IdAndStatusTrue(id);
    }

    @Override
    public Mono<CommonResponse> getLikes(Long id, Principal principal, Pageable pageable) {
        CommonResponse commonResponse = new CommonResponse();

        return Mono.fromCallable(() -> likeRepository.findByHighlights_IdAndStatusTrue(id, pageable))
                .subscribeOn(Schedulers.boundedElastic()) // Retains repository call on boundedElastic for blocking operations
                .flatMap(likes -> {
                    if (likes == null || !likes.hasContent()) {
                        // Handle no likes scenario
                        commonResponse.setMeta(new MetaData(false, CommonMessages.REQUEST_SUCCESS,
                                200, "No likes found for the given highlight reel ID: " + id));
                        commonResponse.setData(PaginationData.builder().data(new ArrayList<>()).count(0L).build());
                        commonResponse.setStatus(StatusType.STATUS_SUCCESS);
                        return Mono.just(commonResponse);
                    }

                    // Process likes and build the response
                    return Flux.fromIterable(likes.getContent())
                            .flatMap(like -> getLikeResponse(like)
                                    .onErrorResume(e -> {
                                        log.error("Error while retrieving LikeResponseDto for like ID: {}", like.getId(), e);
                                        return Mono.empty(); // Skip the errored like
                                    })
                            )
                            .collectList()
                            .flatMap(responses -> {
                                long totalLikes = getLikesCount(id);
                                return retrieveData(commonResponse, PaginationData.builder()
                                        .data(responses)
                                        .count(totalLikes)
                                        .build(), "Likes retrieved successfully");
                            });
                })
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while fetching likes for highlights ID: " + id, e.getMessage()));
    }

    private HighlightsDto convertToHighlightsDto(PrimaryUserDetails primaryUserDetails, Highlights highlights, Principal principal,
                                                 PrimaryUserDetails referenceUserDetails) {
        String profileReelUrl = primaryUserDetails.getUserImage().stream()
                .filter(reel -> reel.getImageType().equals(getReelType(primaryUserDetails)))
                .map(UserImages::getImageUrl)
                .findFirst()
                .orElse("");

        Set<Like> likes = highlights.getLikes().stream().filter(Like::getStatus).collect(Collectors.toSet());
        Set<Share> shares = highlights.getShare().stream().filter(Share::getStatus).collect(Collectors.toSet());

        List<LikeType> likeTypes = likes.stream()
                .filter(like -> like.getUserName().equals(principal.getName()))
                .flatMap(like -> like.getLikeTypes().stream())
                .toList();

        ReferenceDto reference = null;

        if(referenceUserDetails != null && highlights.getReferencePost() != null){
            // Process profile reel URL
            String referenceProfileReelUrl = referenceUserDetails.getUserImage().stream()
                    .filter(reel -> reel.getImageType().equals(getReelType(referenceUserDetails)))
                    .map(UserImages::getImageUrl)
                    .findFirst()
                    .orElse("");

            reference = ReferenceDto.builder()
                    .id(highlights.getReferencePost().getId())
                    .authUserId(referenceUserDetails.getAuthUserId())
                    .fullName(referenceUserDetails.getFullName())
                    .sport(getSport(referenceUserDetails))
                    .profileImageUrl(referenceProfileReelUrl)
                    .role(referenceUserDetails.getRoles() != null && !referenceUserDetails.getRoles().isEmpty()
                            ? referenceUserDetails.getRoles().get(0) : null)
                    .status(!highlights.getReferencePost().getFlagged() && highlights.getReferencePost().getStatus())
                    .premium(referenceUserDetails.isPremium())
                    .verified(referenceUserDetails.isVerified())
                    .caption(highlights.getReferencePost().getCaption())
                    .createdAt(highlights.getReferencePost().getCreatedAt())
                    .build();
        }

        return HighlightsDto.builder()
                .id(highlights.getId())
                .authUserId(primaryUserDetails.getAuthUserId())
                .videoUrl(highlights.getVideoUrl())
                .thumbnailUrl(highlights.getThumbnailUrl())
                .caption(highlights.getCaption())
                .sport(getSport(primaryUserDetails))
                .role(primaryUserDetails.getRoles() != null && !primaryUserDetails.getRoles().isEmpty() ? primaryUserDetails.getRoles().get(0) : null)
                .likes(likeTypes)
                .contentType(ContentType.REELS)
                .likesCount(likes.size())
                .shareCount(shares.size())
                .fullName(primaryUserDetails.getFullName())
                .profileImageUrl(profileReelUrl)
                .premium(primaryUserDetails.isPremium())
                .commentsCount(getCommentCountForPost(highlights.getId(),primaryUserDetails.getAuthUserId()))
                .verified(primaryUserDetails.isVerified())
                .status(!highlights.getFlagged() && highlights.getStatus())
                .createdAt(highlights.getCreatedAt())
                .updatedAt(highlights.getUpdatedAt())
                .referencePost(reference)
                .isShared(isSharedForCurrentUser(highlights.getId(), principal.getName()))
                .isCommented(isCommentedForCurrentUser(highlights.getId(), principal.getName()))
                .build();
    }

    private ImageType getReelType(PrimaryUserDetails userDetails) {
        return userDetails.getRegistrationType().equals(REGISTRATION_TYPE_CLUB)
                ? ImageType.CLUB_LOGO
                : ImageType.PROFILE_IMAGE;
    }

    private Sport getSport(PrimaryUserDetails userDetails) {
        return switch (userDetails.getRegistrationType()) {
            case REGISTRATION_TYPE_CLUB -> userDetails.getClubSport();
            case REGISTRATION_TYPE_FAN -> userDetails.getFavSport();
            default -> userDetails.getPrimarySport();
        };
    }

    @Override
    public Mono<CommonResponse> getIdReel(HighlightsDto highlightsDto, Principal principal, String token) {
        CommonResponse commonResponse = new CommonResponse();
        return Mono.fromCallable(() -> reelsRepository.findById(highlightsDto.getId()))
                .flatMap(Mono::justOrEmpty)
                .flatMap(value -> {
                    Set<String> authUserIds = new HashSet<>();
                    authUserIds.add(value.getAuthUserId());
                    String refAuthId;
                    if (value.getReferencePost() != null && value.getReferencePost().getAuthUserId() != null) {
                        authUserIds.add(value.getReferencePost().getAuthUserId());
                        refAuthId = value.getReferencePost().getAuthUserId();
                    } else {
                        refAuthId = null;
                    }
                    return userService.getUsersDetailsFromUserService(authUserIds, token)
                            .flatMap(primaryUserDetails -> {
                                HighlightsDto result;
                                if (refAuthId != null) {
                                    result = convertToHighlightsDto(primaryUserDetails.get(value.getAuthUserId()), value, principal, primaryUserDetails.get(refAuthId));
                                } else {
                                    result = convertToHighlightsDto(primaryUserDetails.get(value.getAuthUserId()), value, principal, null);
                                }
                                result.setStatus(!value.getFlagged() && value.getStatus());
                                return retrievedSuccess(commonResponse, result);
                            });

    }).onErrorResume(Mono::error)
    .subscribeOn(Schedulers.boundedElastic());

    }

    @Override
    public Mono<PostResponse> findAllReels(Pageable pageable, String token) {
        return Mono.fromCallable(()->reelsRepository.findAll(pageable))
                .flatMap(page -> {
                    List<Highlights> highlightsList = page.getContent();
                    if (highlightsList.isEmpty()) {
                        return Mono.just(new ArrayList<HighlightsDto>());
                    }
                    return subMethods.convertReelsToDto(highlightsList);
                })
                .flatMap(list -> {
                    PostResponse postResponse = PostResponse
                            .builder()
                            .posts(list)
                            .totalCount(subMethods.getReelsTotalCount())
                            .build();
                    log.info("LOG :: postResponse : {}",postResponse);
                    return Mono.just(postResponse);
                })
                .onErrorResume(e -> {
                    log.error("LOG :: Error occurred while findAllReels for Admin page : {}",e.getMessage());
                    return Mono.error(e);
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<LikeResponseDto> getLikeResponse(Like like) {
        return getUserDetailsFromUserService(like.getUserName())
                .filter(primaryUserDetails -> primaryUserDetails != null && primaryUserDetails.getAuthUserId() != null) //
                .map(primaryUserDetails -> convertLikeToLikeResponseDto(like, primaryUserDetails))
                .flatMap(Mono::just)
                .onErrorResume(e -> {
                    log.error("Error while retrieving LikeResponseDto", e);
                    return Mono.empty(); // Skip the errored item
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private LikeResponseDto convertLikeToLikeResponseDto(Like like, PrimaryUserDetails primaryUserDetails) {
        UserDetails userDetails = convertPrimaryUserDetailsToUserDetails(primaryUserDetails);
        return LikeResponseDto.builder()
                .likeId(like.getId())
                .likes(like.getLikeTypes())
                .authUserId(like.getUserName())
                .profileImageUrl(userDetails.getProfileImageUrl())
                .fullName(userDetails.getFullName())
                .sport(userDetails.getSport())
                .role(UserRole.valueOf(userDetails.getRole()))
                .premium(userDetails.getPremium())
                .verified(userDetails.getVerified())
                .build();
    }

    @Override
    public Mono<CommonResponse> getActions(GetActionRequestDto getActionRequestDto, Principal principal, Pageable pageable) {
        CommonResponse commonResponse = new CommonResponse();
        return Mono.fromCallable(() -> actionRepository.findByUserNameAndActionType(principal.getName(), getActionRequestDto.getActionType(), pageable))
                .subscribeOn(Schedulers.boundedElastic()) // Retain this if the repository call is blocking
                .flatMap(optionalActions -> {
                    if (optionalActions != null && optionalActions.hasContent()) {
                        List<Action> actions = optionalActions.getContent();
                        if (actions.isEmpty()) {
                            return Mono.empty();
                        }
                        return Flux.fromIterable(actions)
                                .flatMap(action -> convertPrimaryUserDetailsAndReelsForAll(principal, action.getHighlights())
                                        .onErrorResume(Mono::error)
                                )
                                .collectList()
                                .flatMap(highlightsDto -> {
                                    commonResponse.setData(highlightsDto); // Assuming you have a setter for highlights in CommonResponse
                                    return retrievedSuccess(commonResponse, highlightsDto);
                                });
                    } else {
                        log.info("LOG :: Get Action Request action is empty");
                        return Mono.just(commonResponse);
                    }
                })
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while Getting Action Request", e.getMessage()));
    }

    @Override
    public Mono<CommonResponse> getShare(Long id, Principal principal, Pageable pageable) {
        CommonResponse commonResponse = new CommonResponse();
        return Mono.fromCallable(() -> shareRepository.findByHighlights_IdAndStatusTrue(id, pageable))
                .subscribeOn(Schedulers.boundedElastic()) // Keep this if `findByHighlights_IdAndStatusTrue` is blocking
                .flatMap(shares -> {
                    if (shares != null && shares.hasContent()) {
                        return retrieveData(commonResponse, shares.getContent(), "Shares retrieved successfully!");
                    }
                    return retrieveData(commonResponse, "", "No shares found for the given highlights ID: " + id);
                })
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while fetching shares for highlights ID: ", e.getMessage()));
    }

}

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
class PaginationData<T>{
    private Long count;
    private T data;
}
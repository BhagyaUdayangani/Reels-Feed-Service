package com.highlight.post.service.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.dto.*;
import com.highlight.post.entity.cascaded_tables.Comment;
import com.highlight.post.entity.comment_cascaded_tables.Actions;
import com.highlight.post.entity.comment_cascaded_tables.Likes;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import com.highlight.post.entity.primary_user_data.cascadetables.UserImages;
import com.highlight.post.entity.request.comments.*;
import com.highlight.post.entity.request.comments.LikeRequest;
import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.enums.*;
import com.highlight.post.enums.notification.PushNotificationType;
import com.highlight.post.repository.CommentRepository;
import com.highlight.post.repository.ReelsRepository;
import com.highlight.post.service.CommentService;
import com.highlight.post.service.ContentModerationService;
import com.highlight.post.service.NotificationService;
import com.highlight.post.service.UserService;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import java.security.Principal;
import java.util.*;
import java.util.stream.Collectors;

import static com.highlight.post.util.DefaultCommonResponse.*;
import static com.highlight.post.util.DateTimeUtility.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final ReelsRepository reelsRepository;
    private final NotificationService notificationService;
    private final ContentModerationService contentModerationService;
    private final UserService userService;

    public Mono<PrimaryUserDetails> getUserDetailsFromUserService(String authUserId) {
        return userService.fetchUserData(authUserId);
    }

    private int getCountsOfPostsComment(Long imageId, String authUserId){
        return commentRepository.findByComments(imageId,true,authUserId).size();
    }

    private Highlights findByImageId(Long postId){
        return reelsRepository.findById(postId).orElse(null);
    }

    public void sendLikeCommentOtherPost(String postUserId, String currentUserName, String commentUserId, Long postId, String actionByUserId){
        getUserDetailsFromUserService(postUserId)
                .flatMap(postUserName -> {
                    log.info("postUserName : {}", postUserName);
                    notificationService.sendLikeCommentOtherUserPost(
                            commentUserId,
                            currentUserName,
                            postId,
                            postUserName.getFullName(),
                            actionByUserId
                    );
                    return Mono.empty();
                })
                .onErrorResume(e -> {
                    log.error("LOG :: ERROR  occurred while fetching data from the user service : {}", e.getMessage());
                    return Mono.error(e);
                })
                .subscribe(); // Trigger the reactive chain to execute.
    }

    public void sendReplyCommentOtherPost(String postUserId, String currentUserName, String commentUserId, Long postId, String actionByUserId) {
        getUserDetailsFromUserService(postUserId)
                .flatMap(postUserName -> {
                    log.info("postUserName reply: {}", postUserName);
                    notificationService.sendRelyCommentOtherUserPost(
                            commentUserId,
                            currentUserName,
                            postId,
                            postUserName.getFullName(),
                            actionByUserId
                    );
                    return Mono.empty(); // Indicate successful execution of the inner operation.
                })
                .onErrorResume(e -> {
                    log.error("LOG :: ERROR occurred while fetching user data for reply comment notify: {}", e.getMessage());
                    return Mono.empty(); // Handle the error gracefully.
                })
                .subscribe(); // Trigger the reactive chain to execute.
    }

    private String getProfileImageUrl(PrimaryUserDetails primaryUserDetails) {
        ImageType targetImageType = getTargetImageType(primaryUserDetails.getRegistrationType());
        return primaryUserDetails.getUserImage().stream()
                .filter(userImage -> userImage.getImageType().equals(targetImageType))
                .findFirst()
                .map(UserImages::getImageUrl)
                .orElse(null);
    }

    private ImageType getTargetImageType(RegistrationType registrationType) {
        return registrationType.equals(RegistrationType.REGISTRATION_TYPE_CLUB)
                ? ImageType.CLUB_LOGO
                : ImageType.PROFILE_IMAGE;
    }

    private Sport getSports(PrimaryUserDetails primaryUserDetails) {
        return switch (primaryUserDetails.getRegistrationType()) {
            case REGISTRATION_TYPE_CLUB -> primaryUserDetails.getClubSport();
            case REGISTRATION_TYPE_FAN -> primaryUserDetails.getFavSport();
            default -> primaryUserDetails.getPrimarySport();
        };
    }

    private Comment convertDtoToComment(CommentRequestDto commentRequestDto) {
        return commentRequestDto.getCommentId() != null
                ? updateExistingComment(commentRequestDto)
                : createNewComment(commentRequestDto);
    }

    private Comment updateExistingComment(CommentRequestDto commentRequestDto) {
        return commentRepository.findById(commentRequestDto.getCommentId())
                .map(comment -> {
                    comment.setUpdatedAt(getCurrentTimeInSec());
                    comment.setContent(commentRequestDto.getContent());
                    return comment;
                })
                .orElse(null);
    }

    private Comment createNewComment(CommentRequestDto commentRequestDto) {
        return Comment.builder()
                .id(commentRequestDto.getCommentId())
                .authUserId(commentRequestDto.getUserName())
                .replyComments(new ArrayList<>())
                .likes(new ArrayList<>())
                .postId(commentRequestDto.getPostId())
                .actions(new ArrayList<>())
                .content(commentRequestDto.getContent())
                .createdAt(getCurrentTimeInSec())
                .status(true)
                .build();
    }

    private Comment convertUpdateDtoToComment(UpdateCommentRequest updateCommentRequest) {
        // Check if it's a reply comment
        if (updateCommentRequest.getReplyCommentId() != null) {
            return commentRepository.findById(updateCommentRequest.getReplyCommentId())
                    .map(existingComment -> {
                        existingComment.setUpdatedAt(getCurrentTimeInSec());
                        existingComment.setContent(updateCommentRequest.getContent());
                        return existingComment;
                    })
                    .orElse(null); // Handle case where replyCommentId is invalid
        }

        // Create a new comment
        return Comment.builder()
                .id(updateCommentRequest.getReplyCommentId()) // Will be null for a new comment
                .authUserId(updateCommentRequest.getUserName())
                .replyComments(new ArrayList<>())
                .likes(new ArrayList<>())
                .actions(new ArrayList<>())
                .status(true)
                .content(updateCommentRequest.getContent())
                .createdAt(getCurrentTimeInSec())
                .build();
    }

    private Comment saveComment(Comment comment) {
        if (comment == null) {
            throw new IllegalArgumentException("Comment cannot be null");
        }
        return commentRepository.save(comment);
    }

    private List<LikeType> getLikes(String authUserId, Comment comment) {
        if (authUserId == null || comment == null) {
            throw new IllegalArgumentException("AuthUserId and Comment cannot be null");
        }
        return comment.getLikes().stream()
                .filter(like -> authUserId.equals(like.getAuthUserId()) && like.getStatus())
                .map(Likes::getLikeType)
                .distinct() // Optional: Add to avoid duplicate LikeTypes if applicable
                .collect(Collectors.toList());
    }

    private CommentDto convertToDto(PrimaryUserDetails primaryUserDetails, Comment comment, Principal principal) {
        String authUserId = principal.getName();

        // Filter likes
        List<Likes> activeLikes = comment.getLikes().stream()
                .filter(Likes::getStatus)
                .toList();

        // Filter reply comments
        List<Comment> filteredReplyComments = comment.getReplyComments().stream()
                .filter(replyComment -> replyComment.getStatus() ||
                        replyComment.getActions().stream()
                                .noneMatch(action -> action.getActionType() == ActionType.HIDE &&
                                        authUserId.equals(action.getAuthUserId())) || replyComment.getFlagged())
                .toList();

        // Extract role
        String role = Optional.ofNullable(primaryUserDetails.getRoles())
                .filter(roles -> !roles.isEmpty())
                .map(roles -> roles.get(0))
                .orElse(null);

        // Build and return CommentDto
        return CommentDto.builder()
                .commentId(comment.getId())
                .likesCount((long) activeLikes.size())
                .replyCount((long) filteredReplyComments.size())
                .userName(primaryUserDetails.getAuthUserId())
                .content(comment.getContent())
                .likes(getLikes(authUserId, comment)) // Call an existing method
                .role(role)
                .sport(getSports(primaryUserDetails)) // Assuming this method exists
                .postId(comment.getPostId())
                .isPremium(primaryUserDetails.isPremium())
                .profileImageUrl(getProfileImageUrl(primaryUserDetails)) // Assuming this method exists
                .fullName(primaryUserDetails.getFullName())
                .isVerified(primaryUserDetails.isVerified())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    @Override
    public Mono<CommonResponse> addComment(CommentRequestDto commentRequestDto, Principal principal) {
        CommonResponse commonResponse = new CommonResponse();

        return contentModerationService.checkContentModeration(commentRequestDto.getContent())
                .flatMap(isContentModerationPassed -> {
                    if (Boolean.TRUE.equals(isContentModerationPassed)) {
                        return errorOccurredMsg(commonResponse, "The input text contains flagged content.", commentRequestDto);
                    }
                    return fetchAndHandlePost(commentRequestDto, principal, commonResponse);
                })
                .onErrorResume(ex -> errorOccurredMsg(commonResponse, "Error occurred while adding comment", ex.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<CommonResponse> fetchAndHandlePost(CommentRequestDto commentRequestDto, Principal principal, CommonResponse commonResponse) {
        return Mono.fromCallable(() -> findByImageId(commentRequestDto.getPostId()))
                .flatMap(optionalPost -> {
                    if (optionalPost == null) {
                        log.info("LOG :: Post is unavailable post_id : {}", commentRequestDto.getPostId());
                        return dataIsNotAvailable(commonResponse, "Post is not available", commentRequestDto.getPostId() + " is not available")
                                .then(Mono.empty());
                    }
                    return processComment(commentRequestDto, optionalPost, principal, commonResponse);
                });
    }

    private Mono<CommonResponse> processComment(CommentRequestDto commentRequestDto, Highlights post, Principal principal, CommonResponse commonResponse) {
        Comment comment = saveComment(convertDtoToComment(commentRequestDto));
        log.info("LOG :: Comment is added successfully, saved_comment: {}", comment);

        return handleCommentProcessing(comment, post, principal, commonResponse);
    }

    private Mono<CommonResponse> handleCommentProcessing(
            Comment comment,
            Highlights image,
            Principal principal,
            CommonResponse commonResponse) {

        String principalName = principal.getName();

        return getUserDetailsFromUserService(comment.getAuthUserId())
                .flatMap(commentUserDetails -> {
                    // Convert comment to DTO
                    CommentDto commentDto = convertToDto(commentUserDetails, comment, principal);

                    // Save the comment DTO and return a success response
                    return dataIsSaved(commonResponse, "Comment is saved successfully", List.of(commentDto));
                })
                .doOnTerminate(() -> {
                    // Run the notification logic asynchronously when the operation terminates
                    if (!image.getAuthUserId().equals(principalName)) {
                        // Fire-and-forget notification in the background
                        getUserDetailsFromUserService(principalName)
                                .flatMap(primaryUserDetails ->
                                        Mono.fromRunnable(() -> {
                                            if(image.getReferencePost() == null){
                                                notificationService.sendNotification(
                                                        PushNotificationType.COMMENT,
                                                        image.getAuthUserId(),
                                                        primaryUserDetails.getFullName(),
                                                        ContentType.REELS,
                                                        primaryUserDetails.getAuthUserId(),
                                                        comment.getPostId()
                                                );
                                            }
                                            else {
                                                notificationService.sendNotification(
                                                        PushNotificationType.COMMENT_SHARED_POST,
                                                        image.getAuthUserId(),
                                                        primaryUserDetails.getFullName(),
                                                        ContentType.REELS,
                                                        primaryUserDetails.getAuthUserId(),
                                                        comment.getPostId()
                                                );
                                            }
                                        })
                                )
                                .subscribeOn(Schedulers.boundedElastic()) // Fire-and-forget execution on a background thread
                                .subscribe(); // Trigger the execution
                    }
                });

    }

    @Override
    public Mono<Map<Long, Integer>> getCommentsCount(CommentsCountDto commentsCountDto, String authUserId) {
        log.info("LOG :: get Comment Count For highlights");
        return Mono.fromCallable(() -> {
                    // Fetch all comments for the provided predictionIds
                    List<Comment> comments = commentRepository.findByPostIdsAndStatus(commentsCountDto.getIds(), true, authUserId);

                    // Count the comments grouped by predictionId
                    return comments.stream()
                            .collect(Collectors.groupingBy(
                                    Comment::getPostId, // Group by postId (predictionId)
                                    Collectors.summingInt(e -> 1) // Count the number of comments for each predictionId
                            ));
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<Comment> getCommentById(String id) {
        return Mono.fromCallable(() -> commentRepository.findById(id))
                .flatMap(optionalComment -> optionalComment.map(Mono::just).orElseGet(Mono::empty))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> updateCommentReels(UpdateCommentRequest updateCommentRequest, Principal principal) {
        CommonResponse commonResponse = new CommonResponse();

        return contentModerationService.checkContentModeration(updateCommentRequest.getContent())
                .flatMap(isContentModerationPassed -> {
                    if (Boolean.TRUE.equals(isContentModerationPassed)) {
                        return errorOccurredMsg(commonResponse, "The input text contains flagged content.", updateCommentRequest);
                    }
                    return handleCommentUpdate(updateCommentRequest, principal, commonResponse);
                })
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while updating comment", e.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<CommonResponse> handleCommentUpdate(UpdateCommentRequest updateCommentRequest, Principal principal, CommonResponse commonResponse) {
        return getCommentById(updateCommentRequest.getCommentId())
                .flatMap(parentComment -> {
                    Comment replyComment = convertUpdateDtoToComment(updateCommentRequest);
                    log.info("Reply Comment: {}", replyComment);
                    Comment savedReplyComment = saveComment(replyComment);

                    boolean filterComment = parentComment.getReplyComments()
                            .stream()
                            .anyMatch(comment -> comment.getId().equals(savedReplyComment.getId()));
                    if (!filterComment) {
                        parentComment.getReplyComments().add(savedReplyComment);
                    }
                    Comment savedParentComment = saveComment(parentComment);

                    return getUserDetailsFromUserService(principal.getName())
                            .flatMap(primaryUserDetails -> {
                                Highlights highlights = findByImageId(savedParentComment.getPostId());
                                log.info("LOG :: INFO HIGHLIGHTS reply: {}", highlights);

                                if (!parentComment.getAuthUserId().equals(savedReplyComment.getAuthUserId())) {

                                    if(highlights.getAuthUserId().equals(parentComment.getAuthUserId())) {
                                        log.info("LOG :: post auth equal to parent comment");

                                        if(highlights.getReferencePost() != null){
                                            notificationService
                                                    .sendNotification(
                                                            PushNotificationType.COMMENT_SHARED_POST,
                                                            savedParentComment.getAuthUserId(),
                                                            primaryUserDetails.getFullName(),
                                                            ContentType.REELS,
                                                            primaryUserDetails.getAuthUserId(),
                                                            parentComment.getPostId());
                                        }else{

                                            notificationService
                                                    .sendNotification(
                                                            PushNotificationType.REPLY_COMMENT_MY_POST_OTHER_USER,
                                                            savedParentComment.getAuthUserId(),
                                                            primaryUserDetails.getFullName(),
                                                            ContentType.REELS,
                                                            primaryUserDetails.getAuthUserId(),
                                                            parentComment.getPostId());
                                        }
                                    }
                                    else {
                                        log.info("LOG :: post auth not equal to parent comment");

                                        if (!parentComment.getAuthUserId().equals(savedReplyComment.getAuthUserId())) {
                                            log.info("LOG :: this one is for sending notification to user who created the parent comment...");
                                            sendReplyCommentOtherPost(
                                                    highlights.getAuthUserId(),
                                                    primaryUserDetails.getFullName(),
                                                    savedParentComment.getAuthUserId(),
                                                    savedParentComment.getPostId(),
                                                    savedReplyComment.getAuthUserId()
                                            );
                                        }

                                        else {
                                            if (!highlights.getAuthUserId().equals(savedReplyComment.getAuthUserId())) {
                                                log.info("LOG :: this one is for sending notification to user who created the post...");
                                                notificationService
                                                        .sendNotification(
                                                                PushNotificationType.REPLY_COMMENT,
                                                                savedParentComment.getAuthUserId(),
                                                                primaryUserDetails.getFullName(),
                                                                ContentType.REELS,
                                                                primaryUserDetails.getAuthUserId(),
                                                                parentComment.getPostId());
                                            }
                                        }
                                    }
                                }
                                return Mono.just(primaryUserDetails);
                            })
                            .flatMap(primaryUserDetails -> getUserDetailsFromUserService(principal.getName())
                                    .map(userDetails -> convertToDto(userDetails, savedReplyComment, principal))
                            )
                            .flatMap(comments -> retrievedSuccess(commonResponse, List.of(comments)));
                })
                .switchIfEmpty(errorOccurredMsg(commonResponse, "Comment not updated", updateCommentRequest.getCommentId() + " is not available"))
                .onErrorResume(exceptions -> errorOccurredMsg(commonResponse, "Error occurred while updating comment", exceptions.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Actions createActionsFromRequest(UpdateActionRequest updateActionRequest) {
        return Actions.builder()
                .actionType(updateActionRequest.getActionType())
                .authUserId(updateActionRequest.getUserName())
                .remark(updateActionRequest.getRemark())
                .status(updateActionRequest.getStatus())
                .build();
    }

    @Override
    public Mono<CommonResponse> updateActions(UpdateActionRequest updateActionRequest, Principal principal) {
        CommonResponse commonResponse = new CommonResponse();

        return getCommentById(updateActionRequest.getCommentId())
                .flatMap(comment -> {
                    // Update an action list for the comment
                    updateActionsList(comment, updateActionRequest);

                    // Save updated comment
                    return Mono.just(saveComment(comment))
                            .doOnNext(savedComment -> log.info("LOG :: Updated actions: {}", savedComment))
                            .flatMap(savedComment -> buildUpdateActionsResponse(savedComment, principal, commonResponse));
                })
                .switchIfEmpty(errorOccurredMsg(commonResponse, "Comment not found", updateActionRequest.getCommentId() + " is not available"))
                .onErrorResume(e -> errorOccurredMsg(commonResponse, "Error occurred while updating actions", e.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    // Update the action list of a comment
    private void updateActionsList(Comment comment, UpdateActionRequest updateActionRequest) {
        Actions action = createActionsFromRequest(updateActionRequest);

        // Remove an existing action by the same user and add the new one
        comment.getActions().removeIf(existingAction ->
                existingAction.getAuthUserId().equals(updateActionRequest.getUserName()));
        comment.getActions().add(action);
    }

    // Build response after successfully saving the updated comment
    private Mono<CommonResponse> buildUpdateActionsResponse(Comment savedComment, Principal principal, CommonResponse commonResponse) {
        return getUserDetailsFromUserService(savedComment.getAuthUserId())
                .map(userDetails -> convertToDto(userDetails, savedComment, principal))
                .flatMap(commentDto -> retrievedSuccess(commonResponse, commentDto));
    }

    private Likes convertReqToLike(LikeRequest likeRequest) {
        return Likes.builder()
                .authUserId(likeRequest.getUserName())
                .likeType(likeRequest.getLikeType())
                .status(likeRequest.getStatus())
                .build();
    }

    @Override
    public Mono<CommonResponse> updateLikes(LikeRequest likeRequest, Principal principal) {

        return getCommentById(likeRequest.getCommentId())
                .flatMap(parentComment -> {
                    // Update a like list and determine if it's an "unlike"
                    boolean isUnlike = updateLikesList(parentComment, likeRequest);
                    // Save the updated comment
                    return Mono.just(saveComment(parentComment))
                            .doOnNext(savedComment -> log.info("LOG :: Updated likes for comment: {}", savedComment))
                            .flatMap(savedComment -> {
                                CommonResponse commonResponse = new CommonResponse();
                                parentComment.setPostId(likeRequest.getPostId());
                                // Run the notification in the background
                                Mono.fromRunnable(() -> sendLikeNotificationIfNeeded(savedComment, principal, isUnlike, parentComment))
                                        .subscribeOn(Schedulers.boundedElastic()) // Ensures background execution on a different thread
                                        .subscribe();

                                return buildLikeResponse(savedComment, principal, commonResponse); // Return the response immediately
                            });
                })
                .switchIfEmpty(errorOccurredMsg(new CommonResponse(), "Comment not found for liking", PaginationData.builder().data(Collections.emptyList()).count(0L).build()))
                .onErrorResume(ex -> errorOccurredMsg(new CommonResponse(), "Error occurred while updating likes", ex.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    // Update the like list for the comment
    private boolean updateLikesList(Comment comment, LikeRequest likeRequest) {
        List<Likes> likesList = comment.getLikes();
        boolean isUnlike = !likeRequest.getStatus();

        if (isUnlike) {
            likesList.removeIf(existingLike -> existingLike.getAuthUserId().equals(likeRequest.getUserName()));
        } else {
            boolean alreadyLiked = likesList.stream()
                    .anyMatch(existingLike ->
                            existingLike.getAuthUserId().equals(likeRequest.getUserName()) &&
                                    existingLike.getLikeType().equals(likeRequest.getLikeType())
                    );
            if (!alreadyLiked) {
                likesList.add(convertReqToLike(likeRequest));
            }
        }
        comment.setLikes(likesList);
        return isUnlike;
    }

    public Comment findCommentByReply(String replyCommentId) {
        // Iterate through comments to find where replyComments contains the reply
        return commentRepository.findAll().stream()
                .filter(comment -> comment.getReplyComments() != null &&
                        comment.getReplyComments().stream()
                                .anyMatch(reply -> reply.getId().equals(replyCommentId)))
                .findFirst()
                .orElse(null);
    }

    // Send notification if required
    private void sendLikeNotificationIfNeeded(Comment comment, Principal principal, boolean isUnlike, Comment parentComment) {
        // Perform the notification task asynchronously
        getUserDetailsFromUserService(principal.getName())
                .doOnSuccess(userDetails -> {
                    // Send the notification when the user details are successfully fetched
                    if (!comment.getAuthUserId().equals(principal.getName()) && !isUnlike) {
                        Highlights image;
                        if (parentComment.getPostId() != null) {
                            image = findByImageId(parentComment.getPostId());
                        } else {
                            Comment commentByReply = findCommentByReply(parentComment.getId());
                            image = findByImageId(commentByReply.getPostId());
                        }
                        log.info("LOG :: INFO Image : {}", image);
                        if (!principal.getName().equals(comment.getAuthUserId())) {
                            notificationService.sendLikeNotification(
                                    PushNotificationType.LIKE_COMMENT,
                                    parentComment.getAuthUserId(),
                                    userDetails.getFullName(),
                                    ContentType.REELS,
                                    userDetails.getAuthUserId(),
                                    parentComment.getPostId()
                            );
                        } else {
                            sendLikeCommentOtherPost(
                                    image.getAuthUserId(),
                                    userDetails.getFullName(),
                                    comment.getAuthUserId(),
                                    parentComment.getPostId(),
                                    principal.getName()
                            );
                        }
                    }
                })
                .subscribe(); // Ensure the notification service runs asynchronously
    }

    // Build the response after updating likes
    private Mono<CommonResponse> buildLikeResponse(Comment comment, Principal principal, CommonResponse commonResponse) {
        return getUserDetailsFromUserService(comment.getAuthUserId())
                .map(commentOwnerDetails -> convertToDto(commentOwnerDetails, comment, principal))
                .flatMap(commentDto -> retrievedSuccess(
                        commonResponse,
                        PaginationData.builder().data(List.of(commentDto)).count(1L).build()
                ));
    }

    private void deleteComment(Comment comment) {
        comment.setStatus(false);
        comment.setUpdatedAt(getCurrentTimeInSec());
        commentRepository.save(comment);
        log.info("LOG :: Comment deleted: {}", comment.getId());
    }

    protected void deleteAllComments(Comment comment) {
        comment.getReplyComments().forEach(this::deleteComment); // Delete reply comments recursively
        deleteComment(comment); // Delete the parent comment
    }

    private Mono<Comment> getCommentByIdAndUser(String id, String authUserId) {
        return Mono.fromCallable(() -> commentRepository.findByIdAndAuthUserId(id, authUserId)) // Fetch Optional<Comment>
                .flatMap(optionalComment ->
                        optionalComment
                                .map(Mono::just) // Convert the Comment to Mono<Comment> if present
                                .orElseGet(() -> getCommentByPostOwner(id, authUserId)) // Call the method if the comment is not found
                )
                .subscribeOn(Schedulers.boundedElastic()); // Use boundedElastic scheduler for blocking operations
    }

    private Mono<Comment> getCommentByPostOwner(String id, String authUserId) {
        return Mono.fromCallable(() -> commentRepository.findById(id)) // Calls repository to get Optional<Comment>
                .flatMap(optionalComment ->
                        optionalComment
                                .map(comment -> {
                                    Long postId = comment.getPostId(); // Assuming getPostId() is available on Comment
                                    Optional<Highlights> optionalPost = getPost(authUserId, postId);
                                    return Mono.justOrEmpty(optionalPost) // Convert Optional<Post> to Mono<Post>
                                            .map(post -> comment) // Return comment if the post is present
                                            .switchIfEmpty(Mono.empty()); // If no post is found, return empty Mono
                                })
                                .orElseGet(Mono::empty) // If no comment is found, return empty Mono
                )
                .subscribeOn(Schedulers.boundedElastic()); // Use boundedElastic scheduler for blocking operations
    }

    private Optional<Highlights> getPost(String authUserId, Long postId) {
        return reelsRepository.findByAuthUserIdAndIdAndFlaggedFalse(authUserId, postId);
    }

    @Transactional
    @Override
    public Mono<CommonResponse> deleteComment(DeleteRequest deleteRequest) {
        CommonResponse commonResponse = new CommonResponse();
        return getCommentByIdAndUser(deleteRequest.getCommentId(), deleteRequest.getUserName())
                .doOnTerminate(() -> log.info("Attempting to delete comment with ID: {}", deleteRequest.getCommentId())) // Optional: log when deletion starts
                .flatMap(comment -> {
                    deleteAllComments(comment); // Perform the delete operation
                    return deleteSuccessfully(commonResponse, "Comment is deleted successfully");
                })
                .switchIfEmpty(errorOccurredMsg(commonResponse, "Comment not found", deleteRequest.getCommentId() + " is not available"))
                .onErrorResume(ex -> errorOccurredMsg(commonResponse, "Error occurred while deleting comment", ex.getMessage()))
                .subscribeOn(Schedulers.boundedElastic()); // Ensure the blocking operation runs in the correct thread pool
    }

    public Mono<Map<String, PrimaryUserDetails>> getUsersDetailsFromUserService(Set<String> ids, String token) {
        return userService.getUsersDetailsFromUserService(ids, token);
    }

    @Override
    public Mono<CommonResponse> getParentComment(
            GetCommentRequest getCommentRequest,
            Pageable pageable,
            Principal principal,
            String token) {

        CommonResponse commonResponse = new CommonResponse();

        return Mono.fromCallable(() -> commentRepository.findByPostIdAndStatus(
                        getCommentRequest.getPostId(), true, principal.getName(), pageable))
                .flatMap(comments -> {
                    if (comments != null && !comments.isEmpty()) {
                        log.info("LOG :: Parent Comments are available for this imageId : {}", getCommentRequest.getPostId());

                        // Collect unique authUserIds
                        Set<String> authUserIds = comments.getContent().stream()
                                .map(Comment::getAuthUserId)
                                .collect(Collectors.toSet());

                        if (authUserIds.isEmpty()) {
                            log.info("LOG:: authUserIds are empty");
                            return Mono.just(new CommonResponse());
                        }

                        // Fetch user details in bulk
                        return getUsersDetailsFromUserService(authUserIds, token)
                                .flatMap(userDetailsMap ->
                                        Flux.fromIterable(comments.getContent())
                                                .mapNotNull(comment -> {
                                                    PrimaryUserDetails userDetails = userDetailsMap.get(comment.getAuthUserId());
                                                    if (userDetails != null) {
                                                        return convertToDto(userDetails, comment, principal);
                                                    } else {
                                                        log.warn("LOG :: No user details found for authUserId: {}", comment.getAuthUserId());
                                                        return null; // Handle missing user details if required
                                                    }
                                                })
                                                .filter(Objects::nonNull) // Exclude null values
                                                .collectList()
                                )
                                .flatMap(commentList -> {
                                    commentList.sort(Comparator.comparing(CommentDto::getCreatedAt).reversed());
                                    return retrievedSuccess(commonResponse,
                                            new PaginationComment(commentList, getCountsOfPostsComment(getCommentRequest.getPostId(), principal.getName())));
                                });
                    }

                    // No comments found
                    return retrievedSuccess(commonResponse, new PaginationComment(new ArrayList<>(), 0));
                })
                .onErrorResume(exceptions ->
                        errorOccurredMsg(commonResponse, "Error occurred while retrieving parent comments", exceptions.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<CommonResponse> getChildComment(GetChildCommentRequest getChildCommentRequest, Principal principal, String token) {
        Pageable pageable = PageRequest.of(
                (int) getChildCommentRequest.getPageNumber(),
                (int) getChildCommentRequest.getPageSize(),
                Sort.by(Sort.Order.desc("createdAt"))
        );

        return getCommentById(getChildCommentRequest.getParentId())
                .flatMap(parentComment -> {
                    // Filter and sort reply comments
                    List<Comment> replyComments = parentComment.getReplyComments().stream()
                            .filter(comment -> comment.getStatus() || comment.getFlagged() ||
                                    comment.getActions().stream()
                                            .noneMatch(action -> action.getActionType().equals(ActionType.HIDE)
                                                    && action.getAuthUserId().equals(principal.getName())))
                            .sorted(Comparator.comparing(Comment::getCreatedAt).reversed())
                            .collect(Collectors.toList());

                    if (replyComments.isEmpty()) {
                        return retrievedSuccess(new CommonResponse(), new PaginationComment(new ArrayList<>(), 0));
                    }

                    int start = (int) pageable.getOffset();
                    int end = Math.min(start + pageable.getPageSize(), replyComments.size());

                    // Validate pagination
                    if (start >= replyComments.size()) {
                        return paginationFailed(new CommonResponse());
                    }

                    // Paginate the comments
                    List<Comment> paginatedComments = replyComments.subList(start, end);

                    // Collect unique authUserIds for bulk user detail retrieval
                    Set<String> authUserIds = paginatedComments.stream()
                            .map(Comment::getAuthUserId)
                            .collect(Collectors.toSet());

                    if (authUserIds.isEmpty()) {
                        log.info("LOG:: authUserIds are empty in child comment");
                        return Mono.just(new CommonResponse());
                    }

                    return getUsersDetailsFromUserService(authUserIds, token)
                            .flatMap(userDetailsMap -> Flux.fromIterable(paginatedComments)
                                    .mapNotNull(comment -> {
                                        PrimaryUserDetails userDetails = userDetailsMap.get(comment.getAuthUserId());
                                        if (userDetails != null) {
                                            return convertToDto(userDetails, comment, principal);
                                        } else {
                                            log.warn("LOG :: No user details found for userId: {}", comment.getAuthUserId());
                                            return null;
                                        }
                                    })
                                    .filter(Objects::nonNull) // Exclude null values
                                    .collectList()
                            )
                            .flatMap(comments -> {
                                comments.sort(Comparator.comparing(CommentDto::getCreatedAt).reversed());
                                return retrievedSuccess(
                                        new CommonResponse(),
                                        new PaginationComment(comments, parentComment.getReplyComments().size())
                                );
                            });
                })
                .switchIfEmpty(errorOccurredMsg(new CommonResponse(), "Comment not found.", "Error occurred while retrieving comment"))
                .onErrorResume(ex -> errorOccurredMsg(new CommonResponse(), "Error occurred while retrieving comment", ex.getMessage()))
                .subscribeOn(Schedulers.boundedElastic());
    }

}

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
class PaginationComment {
    private List<CommentDto> list;
    private int size;

}
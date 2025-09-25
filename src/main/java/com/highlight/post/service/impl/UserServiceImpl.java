package com.highlight.post.service.impl;

import com.highlight.post.dto.UserRequestDto;
import com.highlight.post.dto.UserSummaryData;
import com.highlight.post.dto.UsersAnalyticsRequest;
import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import com.highlight.post.entity.response.CommonUserDataResponse;
import com.highlight.post.exceptions.RuntimeExceptions;
import com.highlight.post.service.UserService;
import com.mongodb.Function;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final WebClient webClient;

    @Value("${api.user.service.user-all-details}")
    private String userAllDetailsUrl;

    @Value("${api.user.service.details}")
    private String userDetailsUrl;

    @Override
    public Mono<Map<String, PrimaryUserDetails>> getUsersDetailsFromUserService(Set<String> userIds, String token) {

        // Fetch data from external service
        UsersAnalyticsRequest usersAnalyticsRequest = UsersAnalyticsRequest.builder()
                .authUserIds(userIds)
                .build();
        log.info("LOG:: getUsersDetailsFromUserService {}", usersAnalyticsRequest);

        return webClient.post()
                .uri(userAllDetailsUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .header(HttpHeaders.AUTHORIZATION, token)
                .body(BodyInserters.fromValue(usersAnalyticsRequest))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<List<UserSummaryData<Object>>>() {})
                .map(response -> {
                    log.info("LOG:: primaryUserDetails {}", response);
                    if (response == null || response.isEmpty()) {
                        log.warn("No user details found");
                        return new HashMap<String, PrimaryUserDetails>();
                    }
                    return response.stream()
                            .map(UserSummaryData::getPrimaryData)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toMap(PrimaryUserDetails::getAuthUserId, userDetails -> userDetails));
                })
                .onErrorResume(e -> {
                    log.error("Error occurred while fetching user details: {}", e.getMessage(), e);
                    return Mono.just(new HashMap<>());
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

    @Override
    public Mono<PrimaryUserDetails> fetchUserData(String userId) {
        return fetchUserData(userId, webClient, userDetailsUrl, authResponse -> {
            if (authResponse.getData() != null && authResponse.getData().getPrimaryData() != null) {
                log.info("LOG:: Successfully fetched user details");
                return authResponse.getData().getPrimaryData();
            }
            throw new RuntimeExceptions("Primary user details not found");
        });
    }

    static <T> Mono<T> fetchUserData(String authUserId, WebClient webClient, String userDetailsUrl,
                                     Function<CommonUserDataResponse, T> responseMapper) {
        UserRequestDto reqBody = UserRequestDto.builder()
                .authUserId(authUserId)
                .build();

        return webClient.post()
                .uri(userDetailsUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(reqBody))
                .retrieve()
                .bodyToMono(CommonUserDataResponse.class)
                .flatMap(authResponse -> {
                    if (authResponse != null) {
                        try {
                            return Mono.just(responseMapper.apply(authResponse));
                        } catch (Exception e) {
                            return Mono.error(new RuntimeException("Error mapping response data", e));
                        }
                    } else {
                        return Mono.error(new RuntimeException("User details not found"));
                    }
                })
                .onErrorMap(e -> {
                    log.error("LOG:: Error occurred while fetching user details", e);
                    return new RuntimeException("Error occurred while fetching user details", e);
                });
    }

}

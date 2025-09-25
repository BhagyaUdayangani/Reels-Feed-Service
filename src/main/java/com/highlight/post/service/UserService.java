package com.highlight.post.service;

import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Set;

@Service
public interface UserService {

    Mono<Map<String, PrimaryUserDetails>> getUsersDetailsFromUserService(Set<String> userIds, String token);

    Mono<PrimaryUserDetails> fetchUserData(String authUserId);

}

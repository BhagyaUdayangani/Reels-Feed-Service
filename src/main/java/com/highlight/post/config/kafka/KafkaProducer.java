package com.highlight.post.config.kafka;

import com.admin.service.dto.ReportDto;
import com.spordee.authentication.controller.request.Notification.NotificationRequestDto;
import com.spordee.user.dto.request.PostCount;
import com.spordee.user.entity.notification.FollowersDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KafkaProducer {

    private final KafkaTemplate<String, NotificationRequestDto> kafkaTemplate;

    private  final KafkaTemplate<String, PostCount> postCountKafkaTemplate;

    private final KafkaTemplate<String, FollowersDto> followersKafkaTemplate;

    private final KafkaTemplate<String, ReportDto> kafkaTemplateReport;

    private final KafkaTemplate<String, Long> kafkaTemplateDeletePost;

    @Value("${spring.kafka.topic.requests.notification}")
    private String notificationTopic;

    @Value("${spring.kafka.topic.requests.post-count}")
    private String postCountTopic;

    @Value("${spring.kafka.topic.requests.report.admin}")
    private String reportTopic;

    @Value("${spring.kafka.topic.requests.followers-new-post}")
    private String followersNewPostTopic;

    @Value("${spring.kafka.topic.requests.delete-post}")
    private String deletePostTopic;

    public void sendMessage(NotificationRequestDto message) {
        kafkaTemplate.send(notificationTopic, message);
    }

    public void sendPostCount(PostCount postCount) {
        postCountKafkaTemplate.send(postCountTopic, postCount);
    }

    public void sendFollowersNewPost(FollowersDto followersDto){followersKafkaTemplate.send(followersNewPostTopic,followersDto);}

    public void sendReport(ReportDto reportDto){kafkaTemplateReport.send(reportTopic, reportDto);}

    public void sendDeletePost(Long postId) {
        kafkaTemplateDeletePost.send(deletePostTopic, postId);
    }

}

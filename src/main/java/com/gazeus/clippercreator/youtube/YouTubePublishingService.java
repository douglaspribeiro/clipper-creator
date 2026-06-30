package com.gazeus.clippercreator.youtube;

import com.gazeus.clippercreator.model.User;
import com.gazeus.clippercreator.project.Clip;
import com.gazeus.clippercreator.project.ProjectService;
import com.gazeus.clippercreator.repository.UserRepository;
import com.gazeus.clippercreator.settings.SocialPlatform;
import com.gazeus.clippercreator.settings.UserSocialAccount;
import com.gazeus.clippercreator.settings.UserSocialAccountRepository;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@Service
public class YouTubePublishingService {

    private static final String UPLOAD_URL = "https://www.googleapis.com/upload/youtube/v3/videos";

    private final ProjectService projectService;
    private final UserRepository userRepository;
    private final UserSocialAccountRepository socialAccountRepository;
    private final YouTubeOAuthService youTubeOAuthService;
    private final RestClient restClient;

    public YouTubePublishingService(ProjectService projectService,
                                    UserRepository userRepository,
                                    UserSocialAccountRepository socialAccountRepository,
                                    YouTubeOAuthService youTubeOAuthService,
                                    RestClient.Builder restClientBuilder) {
        this.projectService = projectService;
        this.userRepository = userRepository;
        this.socialAccountRepository = socialAccountRepository;
        this.youTubeOAuthService = youTubeOAuthService;
        this.restClient = restClientBuilder.build();
    }

    @Transactional
    public String publishClip(Long projectId, Long clipId, String email) {
        Clip clip = projectService.getClipForUser(projectId, clipId, email);
        Path video = publishableVideoPath(clip);
        UserSocialAccount account = youtubeAccount(email);
        String accessToken = youTubeOAuthService.validAccessToken(account);
        Map<?, ?> response = upload(accessToken, clip, video);
        Object id = response == null ? null : response.get("id");
        if (id == null) {
            throw new YouTubePublishingException("O YouTube nao retornou o id do video enviado.");
        }
        return id.toString();
    }

    private Path publishableVideoPath(Clip clip) {
        String path = clip.getVerticalOutputPath() != null ? clip.getVerticalOutputPath() : clip.getOutputPath();
        if (path == null) {
            throw new YouTubePublishingException("Gere o clip antes de publicar no YouTube.");
        }
        Path video = Path.of(path);
        if (!Files.exists(video)) {
            throw new YouTubePublishingException("Arquivo do clip nao encontrado para upload.");
        }
        return video;
    }

    private UserSocialAccount youtubeAccount(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(email));
        UserSocialAccount account = socialAccountRepository.findByUserAndPlatform(user, SocialPlatform.YOUTUBE)
                .orElseThrow(() -> new YouTubePublishingException("Conecte o YouTube nas configuracoes antes de publicar."));
        if (!account.isEnabled() || !account.hasRefreshToken()) {
            throw new YouTubePublishingException("Conecte o YouTube nas configuracoes antes de publicar.");
        }
        return account;
    }

    private Map<?, ?> upload(String accessToken, Clip clip, Path video) {
        try {
            HttpHeaders jsonHeaders = new HttpHeaders();
            jsonHeaders.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<Map<String, Object>> metadata = new HttpEntity<>(metadata(clip), jsonHeaders);

            HttpHeaders videoHeaders = new HttpHeaders();
            videoHeaders.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            HttpEntity<FileSystemResource> media = new HttpEntity<>(new FileSystemResource(video), videoHeaders);

            MultiValueMap<String, Object> multipart = new LinkedMultiValueMap<>();
            multipart.add("metadata", metadata);
            multipart.add("media", media);

            String uri = UriComponentsBuilder.fromUriString(UPLOAD_URL)
                    .queryParam("uploadType", "multipart")
                    .queryParam("part", "snippet,status")
                    .toUriString();

            return restClient.post()
                    .uri(uri)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipart)
                    .retrieve()
                    .body(Map.class);
        } catch (RuntimeException e) {
            throw new YouTubePublishingException("Falha ao enviar video para o YouTube.", e);
        }
    }

    private Map<String, Object> metadata(Clip clip) {
        String description = clip.getDescription() == null ? "" : clip.getDescription();
        return Map.of(
                "snippet", Map.of(
                        "title", clip.getTitle(),
                        "description", description
                ),
                "status", Map.of(
                        "privacyStatus", "private",
                        "selfDeclaredMadeForKids", false
                )
        );
    }
}

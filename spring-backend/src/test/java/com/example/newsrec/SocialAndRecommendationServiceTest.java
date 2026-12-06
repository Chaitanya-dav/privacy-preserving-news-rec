package com.example.newsrec;

import com.example.newsrec.bookmark.Bookmark;
import com.example.newsrec.bookmark.BookmarkRepository;
import com.example.newsrec.bookmark.BookmarkService;
import com.example.newsrec.comment.Comment;
import com.example.newsrec.comment.CommentDtos.UpdateCommentRequest;
import com.example.newsrec.comment.CommentRepository;
import com.example.newsrec.comment.CommentService;
import com.example.newsrec.common.ApiException;
import com.example.newsrec.follow.FollowRepository;
import com.example.newsrec.follow.FollowService;
import com.example.newsrec.like.Like;
import com.example.newsrec.like.LikeRepository;
import com.example.newsrec.like.LikeService;
import com.example.newsrec.news.NewsDtos.FlaskNewsArticle;
import com.example.newsrec.news.NewsDtos.NewsArticleDto;
import com.example.newsrec.news.NewsService;
import com.example.newsrec.notification.NotificationService;
import com.example.newsrec.post.Post;
import com.example.newsrec.post.PostDtos.UpdatePostRequest;
import com.example.newsrec.post.PostRepository;
import com.example.newsrec.post.PostService;
import com.example.newsrec.privacy.PrivacyService;
import com.example.newsrec.privacy.ReadingInteraction;
import com.example.newsrec.privacy.ReadingInteractionRepository;
import com.example.newsrec.recommendation.RecommendationService;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserRepository;
import com.example.newsrec.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class SocialAndRecommendationServiceTest {

    private UserRepository userRepository;
    private FollowRepository followRepository;
    private PostRepository postRepository;
    private LikeRepository likeRepository;
    private CommentRepository commentRepository;
    private BookmarkRepository bookmarkRepository;
    private ReadingInteractionRepository interactionRepository;
    private NotificationService notificationService;
    private UserService userService;
    private NewsService newsService;
    private MockRestServiceServer mockFlaskServer;

    private User alice;
    private User bob;

    @BeforeEach
    void setup() {
        userRepository = mock(UserRepository.class);
        followRepository = mock(FollowRepository.class);
        postRepository = mock(PostRepository.class);
        likeRepository = mock(LikeRepository.class);
        commentRepository = mock(CommentRepository.class);
        bookmarkRepository = mock(BookmarkRepository.class);
        interactionRepository = mock(ReadingInteractionRepository.class);
        notificationService = mock(NotificationService.class);

        userService = new UserService(userRepository, followRepository);

        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:5000");
        mockFlaskServer = MockRestServiceServer.bindTo(builder).build();
        newsService = new NewsService(builder.build());

        alice = new User();
        alice.setId("u1");
        alice.setName("Alice");
        alice.setUsername("alice");
        alice.setEmail("alice@example.com");
        alice.setPreferredCategories(List.of("technology"));

        bob = new User();
        bob.setId("u2");
        bob.setName("Bob");
        bob.setUsername("bob");
        bob.setEmail("bob@example.com");

        when(userRepository.findById("u1")).thenReturn(Optional.of(alice));
        when(userRepository.findById("u2")).thenReturn(Optional.of(bob));
        when(userRepository.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));
        when(userRepository.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(bob));
    }

    @Test
    void nonOwnerCannotEditOrDeleteAnotherUsersPost() {
        PostService postService = new PostService(postRepository, userService, userRepository, newsService, likeRepository, followRepository);
        Post p = new Post();
        p.setId("p1");
        p.setAuthorId("u1");
        p.setCaption("Alice post");
        when(postRepository.findById("p1")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> postService.updatePost("p1", "u2", new UpdatePostRequest("Hacked", null, null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("only edit your own");

        assertThatThrownBy(() -> postService.deletePost("p1", "u2"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("only delete your own");
    }

    @Test
    void duplicateLikeIsPrevented() {
        LikeService likeService = new LikeService(likeRepository, postRepository, userService, notificationService);
        Post p = new Post();
        p.setId("p1");
        p.setAuthorId("u2");
        p.setLikesCount(1);
        when(likeRepository.existsByUserIdAndTargetTypeAndTargetId("u1", "POST", "p1")).thenReturn(true);
        when(postRepository.findById("p1")).thenReturn(Optional.of(p));

        var result = likeService.like("u1", "POST", "p1");
        assertThat(result.get("likesCount")).isEqualTo(1L);
        verify(likeRepository, never()).save(any(Like.class));
    }

    @Test
    void cannotFollowSelfAndDuplicateFollowIsIdempotent() {
        FollowService followService = new FollowService(followRepository, userRepository, userService, notificationService);

        assertThatThrownBy(() -> followService.follow("u1", "alice"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("cannot follow yourself");

        when(followRepository.existsByFollowerIdAndFollowingId("u1", "u2")).thenReturn(true);
        var res = followService.follow("u1", "bob");
        assertThat(res.get("following")).isEqualTo(true);
        verify(followRepository, never()).save(any());
    }

    @Test
    void commentAndBookmarkOwnershipEnforced() {
        CommentService commentService = new CommentService(commentRepository, postRepository, userService, notificationService);
        Comment c = new Comment();
        c.setId("c1");
        c.setAuthorId("u1");
        when(commentRepository.findById("c1")).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> commentService.update("c1", "u2", new UpdateCommentRequest("Edit")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("only edit your own");

        BookmarkService bookmarkService = new BookmarkService(bookmarkRepository, newsService);
        Bookmark b = new Bookmark();
        b.setUserId("u1");
        b.setNewsId("N00001");
        when(bookmarkRepository.findByUserIdAndNewsId("u2", "N00001")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookmarkService.removeBookmark("u2", "N00001"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Bookmark not found");
    }

    @Test
    void recommendationServiceSendsPseudonymousHistoryAndFallsBackWhenMlUnavailable() {
        PrivacyService privacyService = new PrivacyService(userService, userRepository, interactionRepository);
        RecommendationService recService = new RecommendationService(
                RestClient.builder().baseUrl("http://localhost:5000").build(),
                userService,
                newsService,
                privacyService,
                interactionRepository,
                bookmarkRepository,
                likeRepository
        );

        // Use the mockFlaskServer-bound RestClient directly
        RestClient.Builder builder = RestClient.builder().baseUrl("http://localhost:5000");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        NewsService wiredNewsService = new NewsService(builder.build());
        RecommendationService wiredRecService = new RecommendationService(
                builder.build(), userService, wiredNewsService, privacyService,
                interactionRepository, bookmarkRepository, likeRepository
        );

        ReadingInteraction ri = new ReadingInteraction();
        ri.setUserId("u1");
        ri.setNewsId("N00001");
        when(interactionRepository.findByUserIdOrderByCreatedAtDesc(eq("u1"), any(Pageable.class)))
                .thenReturn(List.of(ri));

        // 1. ML recommendation call (asserting zero PII in payload), followed by catalogue enrichment
        server.expect(requestTo("http://localhost:5000/api/recommend/"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("alice@example.com"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("u1"))))
                .andRespond(withSuccess("""
                        {"mode":"model","recommendations":[
                          {"rank":1,"news_id":"N00002","title":"AI Research","category":"technology","subcategory":"ai","abstract":"Summary","score":0.91,"recommendation_mode":"model"}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        server.expect(requestTo("http://localhost:5000/api/news/?page=1&per_page=100"))
                .andRespond(withSuccess("""
                        {"source":"mind","total":1,"page":1,"per_page":100,"articles":[
                          {"news_id":"N00002","title":"AI Research","category":"technology","subcategory":"ai","abstract":"Summary","image_url":"/api/news/images/N00002.jpg","url":"","source":"MIND dataset"}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        var recResp = wiredRecService.getRecommendationsForUser("u1", 5);
        assertThat(recResp.mode()).isEqualTo("model");
        assertThat(recResp.recommendations()).hasSize(1);
        assertThat(recResp.recommendations().get(0).newsId()).isEqualTo("N00002");

        server.verify();
        server.reset();

        // 2. When Flask /recommend fails, Spring falls back transparently using cached catalogue
        server.expect(requestTo("http://localhost:5000/api/recommend/"))
                .andRespond(withServerError());

        var fallbackResp = wiredRecService.getRecommendationsForUser("u1", 5);
        assertThat(fallbackResp.mode()).isEqualTo("spring_fallback");
        assertThat(fallbackResp.recommendations()).hasSize(1);
        server.verify();
    }
}

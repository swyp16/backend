package kr.moadream.image.adapter.inbound.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Random;
import kr.moadream.TestcontainersConfiguration;
import kr.moadream.auth.application.port.outbound.AccessTokenPort;
import kr.moadream.image.domain.ImageFile;
import kr.moadream.member.application.port.inbound.JoinMemberUseCase;
import kr.moadream.member.application.port.inbound.WithdrawMemberUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.FileSystemUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.client.RestClient;

/** 실제 서버로 보내는 업로드를 확인한다. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ImageUploadTest {

    private static final byte[] HEAD = HexFormat.of().parseHex("89504e470d0a1a0a0000000d49484452");
    private static final byte[] IEND = HexFormat.of().parseHex("0000000049454e44ae426082");
    private static final byte[] PNG = png(45);

    @TempDir
    static Path images;

    @LocalServerPort
    int port;

    @Autowired
    AccessTokenPort accessTokens;

    @Autowired
    Clock clock;

    @Autowired
    JoinMemberUseCase joinMember;

    @Autowired
    WithdrawMemberUseCase withdrawMember;

    String member;

    @Value("${spring.servlet.multipart.max-file-size}")
    DataSize maxFileSize;

    @Value("${spring.servlet.multipart.max-request-size}")
    DataSize maxRequestSize;

    @DynamicPropertySource
    static void imageProperties(DynamicPropertyRegistry registry) {
        registry.add("app.image.local-dir", images::toString);
        registry.add("app.image.base-url", () -> "https://api.test/images");
    }

    @BeforeEach
    void setUp() {
        member = joinMember.join("KAKAO", "image-upload", null, "유나", Instant.now(clock));
    }

    @Test
    void 올린_사진은_내용으로_형식을_정해_그대로_저장한다() {
        byte[] photo = png(2 * 1024 * 1024);

        ResponseEntity<String> response = upload(photo, true);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String key = JsonPath.read(response.getBody(), "$.imageKey");
        assertThat(key).matches("products/[0-9a-f]{64}\\.png");
        assertThat(response.getBody()).contains("\"imageUrl\":\"https://api.test/images/" + key + "\"");
        assertThat(client().get().uri("/images/" + key).retrieve().body(byte[].class)).isEqualTo(photo);
    }

    @Test
    void 서버가_뜬_뒤_저장_폴더가_지워져도_받는다() throws IOException {
        FileSystemUtils.deleteRecursively(images);

        assertThat(upload(PNG, true).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    /** 본문을 끝까지 보내야 Tomcat 이 응답을 다 쓰기 전에 연결을 닫지 않는다. 그래서 HTTP 클라이언트 대신 소켓으로 보낸다. */
    @Test
    void 요청이_한도를_넘으면_413이다() throws IOException {
        Instant now = Instant.now(clock);
        byte[] head = ("--b\r\nContent-Disposition: form-data; name=\"file\"; filename=\"photo.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.US_ASCII);
        byte[] tail = "\r\n--b--\r\n".getBytes(StandardCharsets.US_ASCII);
        byte[] file = new byte[7 * 1024 * 1024];
        String request = "POST /v1/images HTTP/1.1\r\n"
                + "Host: localhost:" + port + "\r\n"
                + "Cookie: AT=" + accessTokens.issue(member, now, now.plusSeconds(60)) + "\r\n"
                + "Content-Type: multipart/form-data; boundary=b\r\n"
                + "Content-Length: " + (head.length + file.length + tail.length) + "\r\n"
                + "Connection: close\r\n\r\n";

        String response;
        try (Socket socket = new Socket("localhost", port)) {
            socket.setSoTimeout(10_000);
            OutputStream out = socket.getOutputStream();
            out.write(request.getBytes(StandardCharsets.US_ASCII));
            out.write(head);
            out.write(file);
            out.write(tail);
            out.flush();
            response = new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }

        assertThat(response).startsWith("HTTP/1.1 413").contains("\"code\":\"CONTENT_TOO_LARGE\"");
    }

    @Test
    void 파일_이름이_길어도_받는다() {
        assertThat(upload(PNG, true, "가".repeat(200) + ".png").getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void 이미지가_아니면_400_INVALID_IMAGE다() {
        ResponseEntity<String> response = upload("<p>text</p>".getBytes(), true);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("\"code\":\"INVALID_IMAGE\"");
    }

    @Test
    void multipart_본문을_읽지_못하면_400이다() {
        Instant now = Instant.now(clock);
        ResponseEntity<String> response = client().post().uri("/v1/images")
                .cookie("AT", accessTokens.issue(member, now, now.plusSeconds(60)))
                .header("Content-Type", "multipart/form-data")
                .body("no boundary")
                .retrieve()
                .onStatus(status -> true, (req, res) -> { })
                .toEntity(String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("\"code\":\"BAD_REQUEST\"");
    }

    @Test
    void multipart_한도는_파일_5MB_요청_6MB다() {
        assertThat(maxFileSize.toBytes()).isEqualTo(5L * 1024 * 1024).isEqualTo(ImageFile.MAX_BYTES);
        assertThat(maxRequestSize.toBytes()).isEqualTo(6L * 1024 * 1024);
    }

    @Test
    void 탈퇴한_회원이_남은_접근_토큰으로_올리면_404이고_저장하지_않는다() {
        byte[] photo = png(46);
        withdrawMember.withdraw(member);

        ResponseEntity<String> response = upload(photo, true);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("\"code\":\"MEMBER_NOT_FOUND\"");
        assertThat(Files.exists(images.resolve(ImageFile.fromContent(photo).key("products").value()))).isFalse();
    }

    @Test
    void 탈퇴한_회원이면_형식이_틀린_파일도_404다() {
        withdrawMember.withdraw(member);

        ResponseEntity<String> response = upload("<p>text</p>".getBytes(), true);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).contains("\"code\":\"MEMBER_NOT_FOUND\"");
    }

    @Test
    void 로그인하지_않으면_401이다() {
        assertThat(upload(PNG, false).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    /** 파일 이름과 Content-Type 은 png 로 보낸다. 형식은 내용으로만 정해진다. */
    private ResponseEntity<String> upload(byte[] content, boolean loggedIn) {
        return upload(content, loggedIn, "photo.png");
    }

    private ResponseEntity<String> upload(byte[] content, boolean loggedIn, String filename) {
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new ByteArrayResource(content)).filename(filename).contentType(MediaType.IMAGE_PNG);
        RestClient.RequestBodySpec request = client().post().uri("/v1/images");
        if (loggedIn) {
            Instant now = Instant.now(clock);
            request.cookie("AT", accessTokens.issue(member, now, now.plusSeconds(60)));
        }
        return request.contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body.build())
                .retrieve()
                .onStatus(status -> true, (req, res) -> { })
                .toEntity(String.class);
    }

    /** 시그니처·IHDR 로 시작하고 IEND 로 끝나는 PNG. 가운데는 임의 바이트다. */
    private static byte[] png(int length) {
        byte[] png = new byte[length];
        new Random(1).nextBytes(png);
        System.arraycopy(HEAD, 0, png, 0, HEAD.length);
        System.arraycopy(IEND, 0, png, length - IEND.length, IEND.length);
        return png;
    }

    private RestClient client() {
        return RestClient.create("http://localhost:" + port);
    }
}

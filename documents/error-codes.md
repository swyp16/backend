# 오류 code 목록

프론트가 화면 분기에 쓰는 오류 `code`를 모은다. 새 `code`를 만드는 PR에서 이 표에 한 줄을 더한다. HTTP 상태 이름으로 채워지는 `code`(`BAD_REQUEST`, `NOT_FOUND` 등)는 적지 않는다.

| code | HTTP 상태 | 뜻 | 화면 처리 |
|---|---|---|---|
| `INVALID_IMAGE` | 400 | 올린 파일이 jpeg·png·webp·gif 이미지가 아니거나 비었다 | 사진 형식을 확인하라고 안내한다 |
| `IMAGE_STORAGE_FULL` | 503 | 저장소 공간이 부족해 사진을 저장하지 않았다 | 잠시 후 다시 시도하라고 안내한다 |
| `MEMBER_NOT_FOUND` | 404 | 회원이 없거나 탈퇴했다 | 로그아웃 처리한다 |

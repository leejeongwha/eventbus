# 애플리케이션 실행 가이드

## 추천 방법: Gradle bootRun

터미널에서 다음 명령어 실행:

```bash
./gradlew bootRun
```

프로파일 지정:
```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

## VSCode에서 실행

### 방법 1: Tasks 사용 (가장 안정적)
1. `Cmd + Shift + P`
2. `Tasks: Run Task` 선택
3. `Gradle: bootRun` 선택

### 방법 2: Run and Debug
1. Run and Debug 패널 열기 (`Cmd + Shift + D`)
2. "Spring Boot via Gradle" 선택
3. 실행 버튼 클릭

## 빌드 후 JAR 실행

```bash
./gradlew bootJar
java -jar build/libs/eventbus-0.0.1-SNAPSHOT.jar
```

## 접속 확인

- 애플리케이션: http://localhost:8080
- H2 Console: http://localhost:8080/h2-console
- Actuator Health: http://localhost:8080/actuator/health

## 문제 해결

### 클래스를 찾을 수 없다는 오류
```bash
# 깨끗한 빌드
./gradlew clean build -x test
./gradlew bootRun
```

### VSCode Java Extension 재시작
1. `Cmd + Shift + P`
2. `Java: Clean Java Language Server Workspace` 실행
3. VSCode 재시작

# CLAUDE.md

이 파일은 이 리포지토리에서 작업하는 Claude Code(claude.ai/code)에게 제공되는 가이드다.

## 프로젝트 배경

"청년 주거 금융 도우미" — KB AI Challenge 공모전 제출용. 솔로 개발, 약 2주 타임라인. 스코프: 사회초년생이 전세/월세 계약 전에 (1) 자신이 받을 수 있는 정책/대출을 확인하고 (2) 희망하는 보증금/월세가 소득 대비 감당 가능한지 진단받는다. 심사 기준은 주로 "정책/대출 매칭 정확도"와 "적정 주거비 진단" 두 가지 — 이 두 축에 기여하지 않는 기능은 의도적으로 후순위로 밀려나 있다.

## 명령어

- 빌드: `./gradlew build`
- 전체 테스트 실행: `./gradlew test`
- 특정 테스트 클래스만 실행: `./gradlew test --tests "com.example.youth_housing_finance.domain.rule.AgeRangeRuleTest"`
- 특정 테스트 메서드만 실행: `./gradlew test --tests "com.example.youth_housing_finance.domain.rule.AgeRangeRuleTest.범위_안_나이는_통과"`
- 로컬 실행: `./gradlew bootRun` (인메모리 H2 DB 사용, 별도 설정 불필요)
- 테스트 리포트: `build/reports/tests/test/index.html`

## 아키텍처

Java 25 / Spring Boot 4.1.0 / Gradle. 패키지 루트: `com.example.youth_housing_finance`.

### 핵심 설계 제약

이 서비스는 시간이 지나면서 이질적인 외부 공공데이터 소스를 여러 개 끌어오게 된다(온통청년 정책 API — XML, MOLIT 실거래가 — 주거유형별로 미묘하게 다른 JSON/XML 스키마 여러 개, LH/마이홈포털, API가 아예 없어 수동 큐레이션해야 하는 금융상품 데이터). 이 아키텍처는 자격요건/매칭 엔진이 특정 소스의 응답 형태에 따라 흔들리지 않도록 하기 위해 존재한다.

**그래서 나온 규칙, 의도적으로 좁게 잡음:** 포트/어댑터(헥사고날 경계)는 오직 "외부 데이터소스" 경계에만 적용한다. 그 외(컨트롤러, 스케줄링 설정, 영속성)는 별도 추상화 계층 없이 평범한 Spring 방식 그대로 둔다. 외부 데이터소스가 아닌 곳에 포트/어댑터를 추가하지 말 것 — 이건 실수가 아니라, 솔로 2주 해커톤 빌드에서 과설계를 피하기 위한 명시적 결정이다.

### 패키지 구조 & 데이터 흐름

- `domain.model` — 순수 record/enum(`UserProfile`, `SupportProgram`, `MarketPriceReference`, `DesiredHousing`, `AffordabilityResult`). 영속성이나 특정 외부 API 형태를 전혀 모른다.
- `domain.rule` — 자격요건 판단 로직.
  - `EligibilityRule`은 `@FunctionalInterface`(`isSatisfiedBy`)이며 `and`/`or`/`negate` 디폴트 메서드를 가진다 — 별도의 `AndRule`/`OrRule`/`NotRule` 클래스 대신 람다 조합으로 단순화한 Specification 패턴.
  - 원자 규칙(`AgeRangeRule`, `IncomeCeilingRule`, `AssetCeilingRule`, `RegionRule`, `HouseholdTypeRule`)은 각각 조건 하나만 책임지며, 특정 정책과 무관하게 독립적으로 단위테스트된다.
  - `PolicyEligibilityRegistry`는 `@PostConstruct init()` 안에서 `programId -> EligibilityRule`(원자 규칙 조합) 매핑을 만든다. 새 정책의 자격요건 추가 = 새 클래스가 아니라 `register(...)` 호출 한 줄. "자격요건을 데이터로 영속화하고 런타임에 규칙 트리로 변환하는 팩토리" 방식도 검토했지만 기각했다 — 정책 개수가 적고(10~15개 수준) 어차피 대부분 수동 큐레이션 대상이라, 알려진 programId별로 규칙 조합을 코드에 직접 박아두는 편이 더 단순하면서도 OCP 관점에서 동등하게 안전하다(새 정책 = 추가적인 등록일 뿐, 기존 규칙 클래스와 엔진은 무수정).
- `domain.port` — 유일한 확장 경계: `PolicyDataPort`(`SupportProgram` 제공)와 `MarketPriceProvider`(`MarketPriceReference` 제공). 둘 다 `infrastructure.external.*` 아래의 어댑터가 구현한다. 새 데이터소스를 추가한다는 건 이 두 인터페이스 중 하나를 구현하는 `@Component` 하나를 추가하는 것뿐 — Spring이 모든 구현체를 `List<PolicyDataPort>`로 자동 수집하므로 다른 건 아무것도 바뀌지 않는다.
- `domain.service` — `PolicyRecommendEngine`(DB에서 후보 정책을 읽어 `PolicyEligibilityRegistry`로 필터링)과 `AffordabilityCalculator`(호출자가 넘긴 `MarketPriceReference`를 기준으로 소득 대비 주거비 진단). 둘 다 별도 repository 포트가 아니라 infrastructure 클래스에 직접 의존한다("의도적으로 만들지 않은 추상화" 참고).
- `infrastructure.persistence` — `SupportProgramEntity` + `SupportProgramMapper`(엔티티 ↔ 도메인 record 변환, 의도적으로 분리) + `SupportProgramJpaRepository`(포트 래핑 없는 순수 Spring Data JPA).
- `infrastructure.external.<source>` — 외부 데이터소스별로 서브패키지 하나씩. 각 소스의 스키마/파싱 지식을 100% 그 안에서 소화하고, 매퍼를 거쳐 도메인 record로 변환한 뒤 경계를 넘긴다. 현재는 `financialproduct`만 존재(`FinancialProductSeedAdapter`, `resources/seed/financial-products.json`을 읽음). 온통청년/MOLIT 어댑터는 아직 만들지 않았다.
- `application.ProgramSyncService` — `PolicyDataPort`/`MarketPriceProvider` 어댑터를 호출하는 유일한 클래스. 앱 기동 시 한 번(`ApplicationRunner`) + 매일 스케줄(`@Scheduled`, `YouthHousingFinanceApplication`에 `@EnableScheduling` 적용됨) 실행되며, 등록된 모든 provider를 순회하면서 소스별로 예외를 격리한다(한 소스가 실패해도 나머지는 계속 진행).

### 요청 경로가 외부 API를 직접 호출하지 않는 이유

`PolicyRecommendEngine`/`AffordabilityCalculator`는 항상 DB만 읽는다. DB는 `ProgramSyncService`의 배치가 채워둔다. 이렇게 하면 요청 지연시간이 DB 조회 1회 + 인메모리 규칙 평가로 제한되고, 데모 중 외부 API 장애나 레이트리밋에 영향받지 않는다.

### 의도적으로 만들지 않은 추상화 (고치지 말 것)

- 영속성 계층에 별도 repository 포트를 두지 않음 — `domain.service` 클래스가 `infrastructure.persistence`를 직접 import한다. DB 교체는 이 프로젝트에서 현실적인 리스크가 아니고, 포트/어댑터 노력은 실제로 이질적인 외부 API 경계에만 쓰기로 함.
- 도메인/웹과 별개인 DTO를 가진 별도 "application" 계층을 두지 않음 — 아직 안 만든 `web` 계층이 도메인 서비스를 직접 호출할 예정.
- `EligibilityCriteria`를 데이터로 영속화하고 런타임 팩토리로 `EligibilityRule` 트리를 만드는 방식은 검토 후 기각, `PolicyEligibilityRegistry`로 대체.

### 알아둬야 할 함정: Jackson 메이저 버전 2개가 공존함

Spring Boot 4.1이 자동 구성하는 JSON 스택은 Jackson 3(`tools.jackson.*`)이다. (향후 온통청년 XML 어댑터에 필요한) `jackson-dataformat-xml`은 아직 Jackson 2(`com.fasterxml.jackson.*`) 계열이라 완전히 다른 클래스이므로, Spring이 자동 등록하는 `ObjectMapper`는 `com.fasterxml.jackson.databind.ObjectMapper` 의존성을 만족시키지 못한다(별도 처리 없이 오토와이어링하면 `NoSuchBeanDefinitionException` 발생). `infrastructure.external.ExternalDataObjectMapperConfig`가 외부 데이터 파싱 전용 Jackson 2 `ObjectMapper` 빈을 명시적으로 제공하며, 이는 Spring이 내부적으로 웹 JSON에 쓰는 것과 의도적으로 분리돼 있다. 새로운 JSON/XML 외부 어댑터를 만들 땐 이 빈을 재사용할 것 — 새로 선언하지 말 것.

### 테스트 컨벤션

- 테스트 메서드명은 `testXxx`가 아니라 시나리오를 설명하는 한글(예: `범위_안_나이는_통과`).
- `UserProfileFixtures.of(...)` (`src/test/.../domain/model/UserProfileFixtures.java`)가 규칙 테스트에서 `UserProfile`을 만드는 표준 방법 — 새 테스트마다 record를 직접 생성하지 말고 재사용할 것.
- `PolicyRecommendEngineIntegrationTest`는 `@SpringBootTest`를 쓰는데, 이게 컨텍스트 기동 시 `ProgramSyncService`의 `ApplicationRunner`를 트리거하므로 테스트 본문이 실행될 때 시드 데이터가 이미 적재돼 있다 — 수동으로 `repository.save(...)`할 필요 없음.

## ⚠️ Placeholder 데이터 — 실제 값으로 취급하지 말 것

`PolicyEligibilityRegistry.init()`, `AffordabilityCalculator`의 `RENT_TO_INCOME_LIMIT`/`ANNUAL_DEPOSIT_CONVERSION_RATE` 상수, `resources/seed/financial-products.json`의 모든 내용은 아키텍처가 컴파일되고 수직 슬라이스가 끝까지 동작하는지 증명하기 위해 만든 미검증 예시 값이며, 사용자가 확인해준 수치가 아니다. 이 값들로 산출된 매칭/적정성 결과를 정답처럼 제시하지 말 것. 이 데이터를 확장할 때도 같은 방식으로 숫자를 임의로 지어내지 말 것 — 새로 채우는 도메인 상수(자격요건 기준, 금융 비율, 상품 상세정보)는 반드시 명시적으로 placeholder라고 표시하고 사용자 확인을 받은 뒤에야 실제 값으로 취급할 것. `resources/seed/README.md` 참고.

## MVP 스코프 (우선순위 참고용)

Core(반드시 완성): 온통청년 정책 어댑터, financial-product 시드 어댑터(완료), MOLIT 실거래가 어댑터(단독다가구+오피스텔 위주). Stretch(우선순위 순): LH 모집공고 조회 1종, 부동산원 가격지수. 명시적으로 스코프 밖: LH 단지정보/예비입주자대기현황, 서울시 열린데이터광장.

## 협업 규범

타당한 설계 선택지가 여러 개 있을 때는 트레이드오프와 함께 명시적으로 제시하고 사용자가 직접 고르게 할 것 — 임의로 하나를 골라 진행하지 말 것. OCP/포트 추상화는 위에 명시된 실제 확장 경계에만 적용한다 — "OCP를 위해서"라는 명분으로 다른 곳에 인터페이스를 추가하는 건 이 프로젝트에서 과설계로 간주한다.

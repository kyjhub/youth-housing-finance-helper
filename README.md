# 편해서 좋아 주거 (Youth Housing Finance Helper)

사회초년생이 전세/월세 계약을 맺기 전에 (1) 자신이 받을 수 있는 청년 주거정책·전월세 대출상품을 확인하고, (2) 희망하는 보증금/월세가 소득 대비 감당 가능한지 진단받을 수 있도록 돕는 서비스입니다. KB AI Challenge 공모전 제출용으로 개발되었습니다.

## 왜 만들었나

청년은 소득·자산·가구 형태에 따라 이용 가능한 주거정책과 전월세 대출상품이 다르지만, 대출상품만 해도 주택도시기금과 여러 시중은행·금융사에 흩어져 있어 조건에 맞는 상품을 일일이 찾아봐야 합니다. 자격요건과 금리·한도 산정 방식도 복잡해 스스로 판단하기 어렵습니다.

편해서 좋아 주거는 신청자 정보와 희망 주택 조건을 입력받아 이용 가능한 정책·대출상품을 매칭하고, 예상 대출한도·월 이자·월 주거비를 유사 실거래 사례와 함께 제시해 계약 전 의사결정을 돕습니다.

## 어떻게 만들었나

정책 공고문처럼 형식이 일정하지 않은 비정형 텍스트는 생성형 AI(Claude)로 분류하고, 자격 판정·금액 계산처럼 정확성이 중요한 영역은 JSON 기반 규칙 엔진으로 분리해 처리합니다. AI 특유의 오류 가능성을 판정 영역에서 배제하고, 결과를 설명 가능하게 만드는 것이 핵심 설계 목표입니다.

- **청년정책 필터링**: 온통청년 API로 수집한 정책 중 주거·정착과 실질적으로 무관한 항목(창업공간 지원 등)을 Claude의 tool-use 강제 스키마로 분류
- **대출 자격 판정·한도 계산**: JSON으로 정의한 규칙 트리(`ALL_OF`/`ANY_OF`/`NOT`/`CONDITION`)를 해석하는 엔진으로 처리 — 새 상품이 추가돼도 코드가 아닌 규칙 데이터만 갱신
- **실거래 비교**: 개인은 매물(호가) API를 쓸 수 없어, 국토교통부 실거래가 API로 수집한 개별 거래 중 희망 조건(지역·주택유형·전용면적)과 가장 가까운 1건을 비교 자료로 제공(예측값 아님)

## 아키텍처

포트/어댑터(헥사고날 경계)는 온통청년·MOLIT·Finlife 등 **외부 데이터소스 연동에만** 적용합니다. 컨트롤러·영속성에는 별도 추상화 계층을 두지 않고 Spring 기본 방식(`@RestController`, Spring Data JPA)을 그대로 씁니다. 정책/대출/실거래 배치 동기화가 매일 외부 API를 호출해 DB에 적재하고, 실제 요청 경로는 DB만 조회해 외부 API 장애·레이트리밋에 영향받지 않도록 격리했습니다.

```mermaid
flowchart TD
    FE["정적 웹 프론트엔드"] --> API["Spring Boot REST API"]
    API --> SVC["추천 애플리케이션 서비스"]
    SVC --> ELIG["청년정책 규칙 엔진"]
    SVC --> LOAN["대출 JSON 자격 엔진"]
    SVC --> CALC["한도·이자 계산 엔진"]
    SVC --> NEAR["유사 실거래 조회"]
    ELIG --> DB[("PostgreSQL")]
    LOAN --> DB
    CALC --> DB
    NEAR --> DB
    EXT["온통청년 · Finlife · 주택도시기금 · MOLIT · Claude"] -. "매일 배치 동기화" .-> DB
```

### 요청 처리 흐름

`/api/loan-recommendations/with-target-house` 기준. 자격 판정 → 한도·이자 계산 → 실거래 비교 순서로 진행되며, 각 단계는 DB에 미리 적재된 JSON 규칙/데이터만 조회합니다(요청 경로에서 외부 API를 직접 호출하지 않음).

```mermaid
sequenceDiagram
    participant U as 사용자
    participant API as REST API
    participant ELIG as 자격 판정 엔진
    participant CALC as 한도·이자 계산 엔진
    participant NEAR as 유사 실거래 조회
    participant DB as PostgreSQL

    U->>API: POST 신청자 + 대상주택 정보
    API->>ELIG: 대출상품별 자격 판정 요청
    ELIG->>DB: 상품별 JSON 규칙 조회
    DB-->>ELIG: 규칙 트리(ALL_OF/ANY_OF/CONDITION)
    ELIG-->>API: 상품별 PASS/FAIL/UNKNOWN
    API->>CALC: PASS한 상품의 한도·이자 계산 요청
    CALC->>DB: 상품별 계산정책(JSON) 조회
    DB-->>CALC: 계산정책
    CALC-->>API: 예상 한도·월 이자
    API->>NEAR: 희망 지역·주택유형·전용면적으로 조회
    NEAR->>DB: 개별 실거래 레코드 중 최근접 1건 조회
    DB-->>NEAR: 실거래 1건(또는 없음)
    NEAR-->>API: 실거래 정보
    API-->>U: 추천 결과 + 예상 비용 + 실거래 비교
```

## 규칙 엔진 작동 원리

대출 자격·한도 판정은 AI가 아니라 JSON으로 정의한 규칙 트리를 해석해서 처리합니다. 아래는 실제 시드 데이터(`청년전용 버팀목전세자금`, `NHUF_YOUTH_BEOTIMOK_JEONSE`)의 자격규칙을 단순화한 예시입니다(수치는 전부 실제 값).

```mermaid
flowchart TD
    ROOT["ALL_OF"] --> A["APPLICANT"]
    ROOT --> B["TARGET_HOUSE"]
    A --> A1["AGE BETWEEN 19~34"]
    A --> A2["NET_ASSET ≤ 345,000,000"]
    A --> A3["ANNUAL_INCOME ≤ 50,000,000"]
    B --> B1["TARGET_HOUSE_DEPOSIT ≤ 300,000,000"]
    B --> B2["TARGET_HOUSE_EXCLUSIVE_AREA ≤ 85"]
```

- 지원 노드: `ALL_OF`(AND), `ANY_OF`(OR), `NOT`(부정), `CONDITION`(실제 비교)
- 실제 규칙은 소득 조건에 혼인·자녀 수에 따른 예외가 `ANY_OF`로 중첩되고, 면적 조건도 나이·세대주 여부에 따라 갈리는 구조까지 표현합니다.
- 판정 결과는 `PASS`/`FAIL`/`UNKNOWN` 세 가지입니다 — 입력값이 없으면 곧바로 불합격 처리하지 않고 `UNKNOWN`으로 남겨, 사용자에게 어떤 항목을 추가로 확인해야 하는지 안내합니다.
- 새 대출상품이 기존 규칙 구조로 표현 가능하면 **코드 변경 없이 JSON 규칙 추가만으로 확장**됩니다.
- 규칙은 사람이 직접 작성하므로, 애플리케이션 기동 시 시드 규칙 전체를 검증합니다. 존재하지 않는 필드,
  타입에 맞지 않는 연산자, 실재하지 않는 enum 값 등을 발견하면 오류를 모두 모아 기동을 중단시킵니다.
  검증하지 않으면 오타가 실제 요청 시점에야 드러나고, 상품 하나의 오타가 추천 요청 전체를 실패시킵니다.

## 화면

### 대출상품 추천

대상주택을 정하지 않아도 신청자 조건만으로 먼저 진단받고, 주택을 정하면 예상 한도·월 주거비까지 확인하는 2단계 구조입니다.

<table>
<tr>
<td width="50%"><img src="assets/screenshots/01-applicant-input.png" alt="신청자 정보 입력"></td>
<td width="50%"><img src="assets/screenshots/03-target-house-input.png" alt="대상주택 조건 입력"></td>
</tr>
<tr>
<td><b>① 신청자 정보</b><br><sub>생년월일·가구·소득·자산·보유주택·기존대출. 혼인 상태나 보유주택 수를 고르면 관련 입력이 펼쳐집니다.</sub></td>
<td><b>③ 대상주택 조건</b><br><sub>희망 지역·계약 형태·보증금·월세·전용면적.</sub></td>
</tr>
</table>

<details>
<summary><b>② 신청자 조건만으로 사전 진단</b> — 후보 7개, 상품별 미판정 항목 표시 <i>(펼쳐 보기)</i></summary>
<br>
<img src="assets/screenshots/02-applicant-results.png" alt="신청자 조건 기반 추천 결과">
<sub>대상주택을 아직 평가하지 않은 상태입니다. 자동 판정을 마친 상품에는 <b>조건 충족</b>, 대상주택 조건이나 기관 심사가 남은 상품에는 <b>추가 확인 필요</b> 배지가 붙고, 무엇을 더 확인해야 하는지(예: 세대원 전원 무주택 여부)를 함께 보여줍니다.</sub>
</details>

<details>
<summary><b>④ 신청자 + 대상주택 기반 추천</b> — 예상 한도·월 이자·월 주거비·유사 실거래 <i>(펼쳐 보기)</i></summary>
<br>
<img src="assets/screenshots/04-loan-results.png" alt="대출상품 추천 결과와 월 주거비">
<sub>상품별 예상 한도와 월 이자를 계산하고, 관리비·공과금을 입력하면 예상 월 주거비를 합산합니다. 전용면적이 가장 비슷한 국토교통부 실거래 사례를 함께 제시하며, 자동 계산에서 제외한 심사 항목은 상품마다 따로 표시합니다.</sub>
</details>

### 청년정책 추천

<table>
<tr>
<td width="50%"><img src="assets/screenshots/05-youth-policy-input.png" alt="청년정책 정보 입력"></td>
<td width="50%"><img src="assets/screenshots/06-youth-policy-results.png" alt="청년정책 추천 결과"></td>
</tr>
<tr>
<td><b>① 신청자 정보</b><br><sub>나이·소득·지역·혼인·취업·학력·전공. 홈에서 입력한 값은 자동으로 불러옵니다.</sub></td>
<td><b>② 추천 결과</b><br><sub>온통청년에서 수집한 정책 중 조건에 맞는 항목을 지원 내용·지원 규모·신청 방법·공식 링크와 함께 보여줍니다.</sub></td>
</tr>
</table>

## API 사용 예시

로컬에서 `docker compose up --build`로 기동한 뒤, 아래처럼 신청자·대상주택 정보를 보내면 됩니다. 아래 요청/응답은 실제로 실행 중인 인스턴스에 호출해서 받은 응답입니다(2026-08-03, 가독성을 위해 일부 필드만 표시).

**요청 시나리오**: 27세, 미혼, 무주택, 연소득 3,200만원 — 서울 관악구 봉천동, 보증금 1억원 전세 희망(전용면적 40㎡)

```bash
curl -X POST http://localhost:8080/api/loan-recommendations/with-target-house \
  -H "Content-Type: application/json" \
  -d '{
    "applicant": {
      "birthDate": "1999-03-15",
      "maritalStatus": "SINGLE",
      "householdRole": "HEAD",
      "singleHouseholdHead": true,
      "allHouseholdMembersHomeless": true,
      "annualIncome": 32000000,
      "employmentStatus": "EMPLOYED",
      "employmentDurationMonths": 24,
      "netAsset": 20000000,
      "childCount": 0,
      "ownedHomes": [],
      "hasExistingLoan": false
    },
    "applicationScenario": {
      "contractType": "NEW",
      "housingType": "JEONSE",
      "targetHouseType": "OTHER",
      "desiredRegion": {"code": "1162010100", "name": "서울특별시 관악구 봉천동"},
      "targetHouseUrbanAreaStatus": "URBAN",
      "deposit": 100000000,
      "monthlyRent": 0,
      "exclusiveArea": 40
    }
  }'
```

**응답 요약** (실제 값, 4개 상품 모두 자격 판정 통과):

| 상품 | 판정 | 예상 대출한도 |
| --- | --- | --- |
| IBK i-ONE 전세대출(SGI) | PASS | 8,000만원 |
| 버팀목전세자금 | PASS | 7,000만원 |
| 우리전세론(주택금융보증) | PASS | 8,000만원 |
| 청년전용 버팀목전세자금 | PASS | 8,000만원 |

**가장 유사한 실거래 사례** (`nearestMarketTransaction`, 예측값 아님):

```json
{
  "buildingType": "DETACHED_HOUSE",
  "region": "서울특별시",
  "housingType": "JEONSE",
  "dealYearMonth": "2026-07",
  "deposit": 110000000.0,
  "monthlyRent": 0.0,
  "exclusiveArea": 40.17
}
```

## 기술 스택

- Java 21 / Spring Boot 3.5.16 / Gradle
- PostgreSQL
- Claude API (청년정책 관련성 분류, 강제 tool-use로 구조화된 출력 보장)
- Docker / Docker Compose

## 주요 API

| 메서드 | 경로 | 설명 |
| --- | --- | --- |
| POST | `/api/loan-recommendations/applicant` | 신청자 정보 기반 대출상품 자격 판정 |
| POST | `/api/loan-recommendations/with-target-house` | 대상 주택 조건 포함, 대출한도·이자·유사 실거래까지 포함한 전체 추천 |
| POST | `/api/youth-policy-recommendations` | 청년정책 추천 |
| GET | `/api/reference-data/lawd-codes` | 법정동 코드(시군구 단위) 조회 |
| GET | `/api/reference-data/legal-dong-codes` | 법정동 코드(읍면동 단위) 조회 |

## 실행 방법

### Docker Compose (권장)

아래 "필요한 환경변수" 표를 참고해 프로젝트 루트에 `.env` 파일을 직접 만든 뒤 실행합니다(`.env`는 보안상 저장소에 커밋하지 않습니다).

```bash
docker compose up --build
```

`backend`(:8080)와 `db`(PostgreSQL, 데이터는 named volume으로 영속화)가 함께 기동됩니다.

### 로컬 실행

인메모리 값 없이 로컬 PostgreSQL이 필요합니다.

```bash
./gradlew bootRun
```

### 필요한 환경변수

| 변수 | 설명 |
| --- | --- |
| `POSTGRES_HOST` / `POSTGRES_PORT` / `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | PostgreSQL 접속 정보 |
| `ANTHROPIC_API_KEY` | Claude API 키 (청년정책 관련성 분류) |
| `YOUTH_POLICY_API_KEY` | 온통청년 API 키 |
| `DATA_GO_KR_SERVICE_KEY` | 공공데이터포털 서비스키 (국토교통부 실거래가) |
| `FINLIFE_API_KEY` (또는 `FINLIFE_FSS_API_KEY`) | 금융감독원 금융상품 통합비교공시 API 키 |

## 테스트

```bash
./gradlew test --tests "*Test"    # 단위 테스트만 (DB 불필요)
./gradlew test                     # 전체 (PostgreSQL 필요)
```

규칙 엔진·계산 엔진·매퍼처럼 로직이 밀집한 곳을 단위 테스트로 다룹니다. 스프링 컨텍스트를 띄우는
`YouthHousingFinanceApplicationTests`만 PostgreSQL이 필요하고, 나머지는 DB 없이 돌아갑니다.
실제 외부 API를 호출하는 수동 스크립트성 테스트는 `@Disabled` 상태로 둡니다.

시드 규칙 JSON을 수정했다면 `EligibilityRuleSetSeedValidationTest`가 DB 없이 규칙 언어 적합성을
검사하므로 이 테스트부터 실행하면 됩니다.

## 데이터 현황

시드 데이터 기준 (2026-08 수집):

- 실거래 데이터 87,412건 (아파트 58,106건 + 오피스텔·단독/다가구·연립다세대 29,306건)
- 대출상품 10개(주택도시기금 7개 + 사기업 3개), 계산정책 10개
- 전국 법정동 코드 20,561건

## ⚠️ 참고

자격요건 기준·금융 비율 등 도메인 상수 일부는 아키텍처 검증을 위한 예시 값이 섞여 있을 수 있습니다. 실제 서비스 적용 전 확인이 필요합니다.

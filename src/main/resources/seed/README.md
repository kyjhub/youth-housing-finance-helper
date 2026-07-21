# 미검증 placeholder 데이터

`financial-products.json`의 정책명/자격요건/신청기간/서류 내용은 사용자가 확인해준 값이 아니라
Claude가 아키텍처 검증(수직 슬라이스가 컴파일·동작하는지 확인)용으로 임의로 채운 예시 데이터다.

`PolicyEligibilityRegistry`에 하드코딩된 자격요건 수치도 마찬가지로 미검증 placeholder다.

실제 제출용 데이터로 쓰기 전에 온통청년/주택도시기금/파인 공시 내용을 직접 확인해서 교체해야 한다.

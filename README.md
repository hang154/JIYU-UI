# JIYU UI

JIYU agent 1.0.3 (4) · Android · com.jiyu.agent

JIYU UI는 JIYU agent의 Android 클라이언트 소스입니다. 누비와 같은 Compose 모듈을 사용합니다. 이 저장소는 출시용 소스를 공개하는 곳이며 UI를 별도로 개발하는 브랜치는 없습니다.

## 대화와 에이전트

일반 단체 메시지는 등록된 사람의 기기로 보냅니다. @누비를 호출하면 지정된 PC가 요청과 직접 선택한 대화를 복호화합니다. PC의 응답, 승인, 거절과 작업 중지에도 같은 libsignal 세션을 사용합니다. PC 관리자에게는 해당 요청이 보입니다. 중계기는 기기 식별자, 전송 시각, 크기와 전달 관계를 볼 수 있습니다.

이 클라이언트는 독립 서비스용입니다. Signal 계정이나 Signal 서버에 접속하지 않습니다. 실제 대화에는 호환되는 PC와 신뢰할 수 있는 등록 파일, HTTPS 중계 주소가 필요합니다. 이 소스에는 독립적으로 운영하는 PC 서비스나 등록 자격 증명이 포함되어 있지 않습니다. 공식 Signal 앱과 동등한 보안이나 독립 감사를 주장하지 않습니다.

## 이용약관과 신고

대화 전에 이용약관에 동의해야 합니다. 단체방의 참여자 정보에서 차단하거나 차단을 해제할 수 있습니다. 단말에서 차단한 사람에게 새 일반 메시지를 보내지 않으며 차단 중에 도착한 대화는 표시하지 않습니다. 이미 다른 단말이 받은 사본은 삭제되지 않습니다.

신고자가 전송을 확인하면 선택한 항목의 본문과 사유, 해당하는 경우 상대방의 가명 식별자와 신고 접수용 난수만 개발자가 운영하는 HTTPS 신고 접수처에 전송됩니다. 신고 본문을 개발자가 읽을 수 있습니다. 전체 대화, 개인키, 연결 파일은 첨부되지 않습니다.

연결 파일을 전달받은 경우 발급자에게 별도로 확인한 지문과 비교하세요. 지원되는 초대 파일은 사용자가 연결을 확인하면 지정된 HTTPS 주소에 기기의 공개키 카드를 제출하고 해당 기기 전용 연결 파일을 발급받습니다. 초대 파일이나 인증정보를 공개하지 마세요. 개인 PC 연결에는 기존 기기별 파일을 그대로 사용할 수 있습니다.

## Build the Android client

Use Linux x86-64, JDK 21, Gradle 8.14.5, Python 3.12, curl, util-linux, Android SDK 36, and Android NDK 28.2.13676358. Set JAVA_HOME and ANDROID_HOME. The build downloads dependencies from Google, Maven Central and Signal's Maven server. The pinned Signal artifacts are verified by SHA-256 before packaging.

    sha256sum -c sources.sha256
    cd nubi-compose-ui
    gradle :jiyu:bundleRelease :nubi-ui-compose:testDebugUnitTest
    gradle :jiyu:assembleDebug
    cd ../jiyu-secure
    ./watch tests/core.sh
    ./watch tests/watch.sh

The release AAB is produced at nubi-compose-ui/jiyu/build/outputs/bundle/release/jiyu-release.aab. Sign your own builds with your own key. The debug application uses the .dev suffix and permits an additional loopback test transport. Use the release variant for HTTPS-only transport.

The original workspace also contains a separate UI demonstration app. Only its Gradle module registration has been omitted here. The Android application, UI sources and resources, native library packaging and session code are shared with the release build.

## Corresponding source and licenses

The JIYU Android application and shared UI in this release are available under [GNU AGPL version 3](LICENSE). You may copy, modify and redistribute them under that license. No warranty is provided. See [NOTICE](NOTICE) and [third-party notices](nubi-compose-ui/jiyu/src/main/assets/licenses). Original component licenses apply to their respective files.

This release includes an unmodified [libsignal source archive](upstream/libsignal-v0.110.0-source.tar.gz) for [v0.110.0](https://github.com/signalapp/libsignal/tree/8e12b1526f34313ca1d5a59dcea355e47caecde8) with its build scripts, dependency manifests and license. Extract with tar -xzf upstream/libsignal-v0.110.0-source.tar.gz and follow the upstream README for rebuilding the Java and Android libraries. The application build uses the corresponding upstream artifacts. [prepare.py](jiyu-secure/prepare.py) excludes desktop and testing binaries from Android and strips debug symbols. Signal Messenger, LLC does not operate or endorse this application.

[Download the complete Android source for 1.0.3](https://github.com/hang154/JIYU-UI/archive/refs/tags/v1.0.3.zip) · [Privacy](https://nubi-i.ryul-lab.com/jiyu/privacy.html)

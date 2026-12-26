# Awaken Voice
Awaken Voice is an independent, offline Android text-to-speech (TTS) engine maintained by SMURF OOD. The first release supports six Bulgarian synthetic voices with contextual word stress, and pronunciation of some English terms in Bulgarian text. It uses Android's standard TTS service and requires no account.

## How to use
Open Awaken Voice, choose a preferred voice, and preview the sample or your own text. In Android's text-to-speech settings, select Awaken Voice as the preferred engine. Applications may also explicitly select one of the six Bulgarian voices using Android's TTS interface.

## Build from source
This archive contains the exact Android source and model assets for the 1.0 release candidate. Use a Java 17+ JDK on Linux with zip/unzip. Place Android SDK platform 36 r02, build-tools 35, ECJ 3.39.0 and bundletool 1.18.2 in the `sdk/` layout: `android-36/android.jar`, `android-15/`, `ecj.jar`, `bundletool.jar`. Download the SDK from Google's official Android repository and the other tools from their upstream repositories. Then run:

```sh
bash release/build-release.sh
```

This produces and validates the unsigned Android App Bundle. No signing credentials are included.

## Licenses and attribution
The original Awaken Voice Android integration is licensed under GNU GPL version 3 or later (see LICENSE). Third-party software, data and models retain their respective licenses:

* BGM TTS 3 Fast voice model: Mony Dochev / BRAIN++, CC BY 4.0, adapted from Sebastian Bodza's Kartoffel-TinyVoca-v0.4. [Model and license](https://huggingface.co/monydochev/bgmtts3-fast). The browser synthesis and stress code are MIT. This is an independent adaptation; the original authors do not endorse it.
* ONNX Runtime Web 1.20.1: MIT and applicable third-party notices.
* eSpeak NG: GPL-3.0-or-later. The English-only text-to-phoneme module is the reproducible offline-speech distribution, pinned to commit `9fdb771e5bfeec518ed7e9f7afc0f27985623a97`, and includes a wrapper adapted from Xenova phonemizer.js (Apache-2.0). See `assets/vendor/espeak-ng/NOTICE.md` and `corresponding-source/` for the precise upstream source and build scripts.

The models and dependencies are included. The separate GPL component's source archives and hashes are included in `corresponding-source/`. See `assets/licenses/` for notices. This archive contains only Awaken Voice, not Travel to Awaken.

Contact: info.smurfbg@gmail.com.

## Complete corresponding-source archive
The repository contains the Android integration and selected readable source files. For all model assets, full browser synthesis source, exact license notices, and third-party corresponding-source archives, download the complete ZIP from the v1.0 release.

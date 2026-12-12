# Ready5G — هل هاتفك جاهز للجيل الخامس؟

An offline Android app that tells you whether your phone supports 5G, and what that means for 5G in Iraq.
تطبيق أندرويد يعمل دون إنترنت، يخبرك هل يدعم هاتفك الجيل الخامس، وماذا يعني ذلك لإطلاق 5G في العراق.

## How it decides
1. **Current network**: if the phone is on 5G standalone now, support is confirmed.
2. **System capability flags** (Android 12+): the radio-access family and the modem's 5G capability flags, where the phone exposes them.
3. **Chipset**: the chipset model is matched against a table of 5G and 4G-only modems. This gives a *likely* answer.
4. **Manual check**: Settings → Mobile networks → Network mode. If any option includes "5G", the phone supports 5G.

Android does not let ordinary apps read the supported frequency bands, so the app links to the model's spec page to check bands n78 (3.5 GHz) and n28 (700 MHz).

## Privacy
- No internet permission. No data collection.
- One optional permission, **Phone**, used only to read the network type.

## Build
```sh
sudo apt install android-sdk-platform-23 aapt apksigner zipalign dalvik-exchange default-jdk
export READY5G_KEYSTORE=/path/to/ready5g.keystore
export READY5G_KS_PASS='your-keystore-password'
./build.sh
```
The signing keystore is not part of this repository.

## Author
Mustafa S. Aljumaily — mustafasadiq@moc.oil.gov.iq. The tool is the author's own and does not represent Missan Oil Company.

## License
MIT

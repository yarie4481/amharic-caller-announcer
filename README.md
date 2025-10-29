📞 Caller Announcer (Flutter + Kotlin)

Caller Announcer is a Flutter app that automatically announces incoming calls in Amharic using Android Text-to-Speech (TTS).
It can speak the caller’s name if the contact exists or read the phone number digit by digit if unknown.

🚀 Features

🔊 Announces incoming calls in Amharic

👤 Reads contact names (if saved in Contacts)

🔢 Speaks phone numbers digit by digit

🗣️ Uses Android Text-to-Speech (TTS)

🔐 Handles permissions automatically

⚙️ Built with Flutter (Frontend) and Kotlin (Native Android Integration)

🎛️ Simple UI for testing and checking service status

🧩 Project Structure
caller_announcer/
├── lib/
│ └── main.dart # Flutter UI + MethodChannel calls
└── android/
└── app/src/main/kotlin/com/example/caller_announcer/
└── MainActivity.kt # Kotlin code for TTS + Call detection

🖥️ Flutter UI Overview (main.dart)

The Flutter app provides a simple control interface with:

Status indicators – Service active/inactive, permissions granted/required

Last caller info – Displays the last announced number or contact

Test Announcement button – Manually trigger a test announcement

Check Status button – Refresh TTS and permission status

Information card – Shows how the app works

Flutter communicates with Kotlin using a MethodChannel named:

static const platform = MethodChannel('caller_announcer');

Available Methods

announceCaller → Announces a given number or contact name

checkTTS → Checks if Text-to-Speech is initialized and ready

⚙️ Android Integration (MainActivity.kt)

The Kotlin code handles:

Permission requests

READ_PHONE_STATE

READ_CONTACTS

READ_CALL_LOG (Android Q+)

Text-to-Speech (TTS)

Initializes in Amharic (Locale("am", "ET"))

Falls back to English if Amharic data is missing

Prompts user to install Amharic voice data if needed

Call detection

Listens to phone state changes via TelephonyManager

When a call is RINGING:

Gets caller name (if in contacts)

Speaks name or phone number in Amharic

Handles “no number” and “unknown” calls gracefully

Speech logic

Converts each number digit to its Amharic equivalent

Adds small delays between digits for clarity

🧠 How It Works

On app launch:

Flutter calls checkTTS via the MethodChannel.

Kotlin initializes TTS and checks permissions.

When an incoming call arrives:

Kotlin retrieves the contact name (if exists).

TTS speaks the contact name or phone number in Amharic.

Users can test functionality with the “Test Announcement” button in Flutter.

📱 Permissions Required
Permission Purpose
READ_PHONE_STATE Detect incoming calls
READ_CONTACTS Identify contact names
READ_CALL_LOG (Android Q+) Access recent call data
INTERNET (optional) For Flutter runtime updates

All permissions are requested dynamically at runtime.

🛠️ Setup & Installation
Prerequisites

Flutter SDK (≥ 3.0)

Android Studio / VS Code

Android SDK (≥ 29)

A physical Android device (recommended)

Steps

Clone the repository

git clone https://github.com/yourusername/caller_announcer.git
cd caller_announcer

Get dependencies

flutter pub get

Run the app

flutter run

Grant permissions
When prompted on the device, allow:

Phone access

Contacts access

🔬 Testing
Test the TTS functionality

From the app UI, tap "Test Announcement" –
The app should say something like:

“የደወለው ቁጥር አንድ ሁለት ሶስት ነው”

Test incoming call announcements

Install the app on your Android device.

Call your phone from another device.

The app should speak the caller name or number in Amharic.

⚠️ Notes

Works only on Android (due to Telephony APIs).

Amharic TTS voice data must be installed on the device.
If unavailable, the app automatically prompts the user to install it.

Ensure battery optimization is disabled for background operation.

🧑‍💻 Technologies Used

Flutter (Dart) – UI and cross-platform logic

Kotlin (Android) – Native system-level integration

TextToSpeech API – Voice synthesis

TelephonyManager – Call state detection

ContactsContract API – Contact lookup

📄 License

This project is licensed under the MIT License.
You’re free to modify and distribute it for personal or educational use.

💬 Credits

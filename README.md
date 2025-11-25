# AI-Powered Smart Meeting Notes

An Android app that automatically documents meetings using speech recognition, AI summarization, and PDF export. Built with Jetpack Compose and Material 3 for a beautiful, modern UI.

---

## ✨ Features

- **Speech-to-Text**: Offline (Vosk) and cloud (Google) speech recognition
- **AI Summarization**: Hugging Face API for meeting summaries
- **Database**: Room for storing notes
- **PDF Export**: Share or save meeting notes as PDFs
- **Modern UI**: Jetpack Compose, Material 3, dark/light mode
- **Settings**: API key management, theme, and more

---

## 🚀 Getting Started

### Prerequisites

- Android Studio Giraffe/Flamingo (2023.2.1+) recommended
- Kotlin 1.8+
- Android API 24+

### Setup

1. **Clone the repo:**
   ```sh
   git clone <your-repo-url>
   ```
2. **Open in Android Studio** and let Gradle sync.
3. **Vosk Model (for offline speech):**
   - Download a model from [Vosk Models](https://alphacephei.com/vosk/models)
   - Place it in `app/src/main/assets/vosk-model`
4. **Google Speech-to-Text (cloud):**
   - Place your service account JSON as `app/src/main/assets/speech-to-text-key.json`
5. **Hugging Face API:**
   - [Sign up](https://huggingface.co/) and get an API key
   - Enter it in the app's Settings screen

---

## 🕹️ Usage

1. Launch the app
2. Tap the mic to record a meeting
3. Stop recording to transcribe and summarize
4. Review, edit, and save your note
5. Export as PDF or share

---

## 🗂️ Project Structure

- `app/src/main/java/my/projects/aiproject/`
  - `MainActivity.kt` — App entry point
  - `MeetingNotesApplication.kt` — App-level setup
  - `data/` — Room entities, DAOs, repositories
  - `ui/` — Compose screens, viewmodels, theme
  - `speech/` — Speech recognition logic
  - `ai/` — AI summarization service
  - `util/` — Utilities (PDF export, network, preferences)

---

## 🛠️ Tech Stack

- **Jetpack Compose** (Material 3)
- **Room Database**
- **Kotlin Coroutines**
- **Vosk** (offline speech)
- **Google Speech-to-Text** (cloud)
- **Hugging Face Inference API**
- **iTextPDF** (PDF export)

---

## 📄 License

MIT License — see [LICENSE](LICENSE)

---

## 🙏 Acknowledgements

- [Vosk](https://alphacephei.com/vosk/)
- [Hugging Face](https://huggingface.co/)
- [Google Cloud Speech-to-Text](https://cloud.google.com/speech-to-text)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [iTextPDF](https://itextpdf.com/)

---

## 💡 Tips

- For best results, use a quiet environment when recording.
- Summarization requires a valid Hugging Face API key and internet connection.
- For long meetings, cloud speech recognition is recommended.

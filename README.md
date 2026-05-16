# WeatherSnap

WeatherSnap is a modern Android application built entirely with Jetpack Compose that allows users to instantly search for live weather data globally, capture real-world photos through a custom CameraX implementation, compress the resulting images, annotate the conditions with field notes, and permanently persist the data into a local Room Database. 

The application utilizes a dark, premium aesthetic focusing heavily on fluid Navigation Compose animations and clean reactive state management.

## 🚀 Tech Stack

- **UI Framework:** Jetpack Compose (Material 3)
- **Architecture:** MVVM (Model-View-ViewModel), Clean Architecture layers
- **Language:** Kotlin
- **Dependency Injection:** Dagger Hilt
- **Network Layer:** Retrofit2 + OkHttp3 + Gson
- **Asynchrony:** Kotlin Coroutines & StateFlow
- **Local Persistence:** Room Database
- **Hardware Integrations:** CameraX (Custom embedded camera view & ImageCapture)
- **Image Loading:** Coil
- **Lifecycle Management:** `androidx.lifecycle:lifecycle-runtime-compose`

## 🛠️ How to Clone and Run

1. **Clone the repository:**
   ```bash
   git clone <your-repository-url>
   cd WeatherSnap
   ```
2. **Open in Android Studio:**
   - Launch Android Studio.
   - Select **File > Open...** and navigate to the `WeatherSnap` project directory.
   - Wait for Gradle to finish syncing the dependencies.
3. **Build and Run:**
   - Connect a physical Android device or start an emulator (API 26+).
   - Click the green **Run** triangle in the toolbar or press `Shift + F10`.
   - *Note: To test the camera integration effectively, a physical Android device is highly recommended.*

## 🧠 Developer Judgment Challenge

### Context
During the process of capturing a weather report, the user transitions across three distinct states:
1. Entering notes and viewing weather metrics.
2. Opening the heavy, hardware-intensive `CameraScreen`.
3. Returning to preview the massive raw bitmap, compressing it on a background thread, and finalizing the report.

### The Challenge
When the user opens the camera to take a photo, the Android OS frequently destroys the parent `CreateReportScreen` and its ViewModel to free up RAM. If the user captures the photo and returns, standard memory-held ViewModel variables (`notes`, `compressedSizeBytes`, `capturedImagePath`) are permanently wiped, completely ruining the user experience and requiring them to type their notes out again.

### The Solution: `SavedStateHandle`
To surgically protect the in-progress report data without resorting to premature database writes or bloated SharedPreference singletons, we heavily utilized `SavedStateHandle` directly injected into the `CreateReportViewModel`.

```kotlin
val notes = savedStateHandle.getStateFlow(KEY_NOTES, "")
val capturedImagePath = savedStateHandle.getStateFlow<String?>(KEY_IMAGE_PATH, null)
```

**Why this approach was chosen:**
1. **OS-Level Protection:** `SavedStateHandle` hooks directly into Android's native `onSaveInstanceState` bundle. When the OS terminates our process during a heavy CameraX operation, Android naturally serializes the `SavedStateHandle` map and survives the process death. 
2. **Zero-Boilerplate Reactivity:** By using `.getStateFlow()`, the data serves a dual purpose. It acts as a standard Jetpack Compose observable stream (using `collectAsStateWithLifecycle`), but every time `.value` is updated, it natively writes straight into the survival bundle. 
3. **Impermanence:** Unlike Room or DataStore, `SavedStateHandle` is intentionally transient. If the user willingly swipes the app away from their recents menu, the incomplete garbage data is instantly purged by the OS—exactly as intended. This keeps the local database pristine for *only* completed reports.

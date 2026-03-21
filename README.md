# 👟 StepSnap

**StepSnap** is a smart Android application designed for fitness enthusiasts who want to track their daily physical activity while capturing visual memories of their journey. It combines real-time step tracking with an integrated image logging system.

---

## ✨ Features

### 🕒 Real-Time Step Tracking
* **Precision Sensors**: Uses the Android `Sensor.TYPE_STEP_COUNTER` for accurate hardware-level tracking.
* **Background Persistence**: Implemented using **Foreground Services**, ensuring the app continues to count steps even when the screen is off or the app is minimized.
* **Live Updates**: Instant UI feedback as you walk.

### 📸 Image Logging (Snap Journal)
* **Visual Progress**: Capture photos directly within the app to document your workout or daily route.
* **Integrated Gallery**: View your "Snaps" in a clean, organized list along with your activity data.

### 🛡️ Robust Architecture
* **Modern Tech**: Built entirely with **Kotlin**.
* **Clean Structure**: Organized package system (`com.example.stepsnap`) for better maintainability.
* **Permission Handling**: Smooth management of Activity Recognition and Camera permissions.

---

## 🛠️ Tech Stack
* **Language**: Kotlin
* **UI**: XML with Material Design 3
* **Components**: 
    * Foreground Services
    * Sensor Manager API
    * CameraX / Intent-based Image Capture
    * SharedPreferences & GSON for data persistence

---

## 🚀 Future Scope (Roadmap)
We are constantly working to make StepSnap better. Upcoming features include:

* **🔥 Calorie Burn Calculator**: Automatically estimate calories burned based on step count and user profile.
* **📊 Daily History Records**: A dedicated "History" tab to view past performance with graphs and weekly summaries.
* **🗺️ Route Mapping**: Integrating Google Maps to visualize the path taken during a walk.
* **🔔 Smart Notifications**: Reminders to keep moving if the daily goal isn't met.

---

## ⚙️ Installation & Setup
1. Clone the repository:
   ```bash
   git clone [https://github.com/Madhu-Wala/StepSnap-Android-App.git](https://github.com/Madhu-Wala/StepSnap-Android-App.git)
   ```
2. Open the project in Android Studio (Ladybug or later).
3. Sync Project with Gradle Files.
4. Run the app on a physical Android device (Sensors are not available on most emulators). You can use it on your phone by installing it by **USB Deugging**.

---

## 📜 Disclaimer & Rights
This project was developed for **educational and learning purposes** as part of an Android development exercise. 

* **License**: All rights reserved. 
* **Note**: This application is not intended for commercial use. The focus was on mastering **Foreground Services**, **Sensor Management**, and **Package Refactoring** in Android Studio.

---
**Developed with ❤️ by [Madhura Walawalkar](https://github.com/Madhu-Wala)**

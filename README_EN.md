# MemoGLM - Inspiration Secondary Creation of AutoGLM Assistant

English | [中文](README.md)

This project is a **deep secondary creation (innovation)** based on [Open-AutoGLM-Android](https://github.com/THUDM/Open-AutoGLM-Android), designed for the "AutoGLM Inspiration Secondary Creation Development" competition.

Building upon the original AutoGLM, MemoGLM introduces **Memory Space**, **Dual Model Pipeline**, **Brand New UI Design**, and smarter **Task Flow Control**, further expanding the boundaries of Agent applications and making the model better understand your phone usage habits.

## 🌟 Core Innovation Features

### 1. 🎨 Global Visual Redesign
- **High-End Rounded Card Style**: Home and Chat UI completely refreshed with a unified rounded card design language.
- **New Interaction Components**:
  - Top: Summary Card + Status Pill
  - Bottom: Rounded Input Bar + Localized Navigation
- **Architecture/Theme Optimization**: Adjusted theme colors and optimized color schemes to ensure a highly unified style across Navigation, Settings, and other pages.

### 2. 🧠 Dual Model Pipeline
- **Role Division**: Collaboration mechanism between **Planning Model (GLM-4.6V)** and **Execution Model (AutoGLM-Phone-9B)**.
- **Independent Configuration**: ModelConfig page supports separate selection for Planning and Execution models, with independent URL validation.
- **Smart Planning**: The Planning Model intervenes when the user sends the first instruction or when execution fails, generating or updating the task plan.

### 3. 💾 Memory Space
- **Personalized Understanding**: Supports uploading screenshots with page numbers; multiple screenshots can be tagged separately to help the large model understand the specific location of user apps.
- **Natural Language Memory**: Supports describing memories in natural language (e.g., "My notepad contains..."), which the model calls upon as needed during task execution, realizing true personalization.
- **Structured Management**: Memory summary includes folders, tags, and notes (rows/columns disabled).

### 4. ⚡ Task Flow & UX Enhancements
- **Flow Control**: Execution loop supports **Pause**, **Resume**, and **Stop** operations, giving users more control.
- **Quick Phrases**: Support adding custom phrases and one-click sending to improve interaction efficiency.
- **Friendly Prompts**: Comprehensive optimization of Chinese prompts and error messages to resolve potential errors in the original Chinese version, providing friendlier status feedback.

---

## Base Features

- 🤖 **AI-Powered Automation**: Uses AutoGLM vision language model to understand screen content and perform operations
- 📱 **No ADB Required**: Completely based on Android Accessibility Service, no computer connection needed
- 🎯 **Natural Language Control**: Describe tasks in natural language, AI automatically plans and executes
- 🔄 **Conversational Interaction**: Supports multi-step tasks, AI remembers context and continues execution
- 🛠️ **Easy to Use**: Simple interface, just input task descriptions

## Interface Demo

![Interface Demo](interface.jpg)

## System Requirements

- **Android Version**: Android 11 (API 30) or higher
- **Device Requirements**: Android device with Accessibility Service support
- **Network Requirements**: Internet connection required to access AutoGLM API
- **Permission Requirements**:
  - Accessibility Service permission (required)
  - Network access permission (required)
  - Query all apps permission (for launching apps)

## Usage Steps

### 1. Install the App

Download the APK file from the Releases page and install it on your Android device.

### 2. Configure API

1. Open the app and go to the "Settings" page
2. Apply for an API Key on Zhipu AI platform (visit https://open.bigmodel.cn/)
3. Fill in the following information:
   - **API Key**: Your Zhipu AI API Key
   - **Base URL**: Default is `https://open.bigmodel.cn/api/paas/v4`
   - **Model Name**:
     - **Planning Model**: Recommended `glm-4.6-v`
     - **Execution Model**: Default `autoglm-phone`
4. Click "Save Settings"

### 3. Enable Accessibility Service

1. On the settings page, click the "Go to Settings" button
2. Find "AutoGLM Android" in the system accessibility settings
3. Enable the accessibility service
4. Return to the app and confirm the status shows "Enabled"
5. In system settings, set this app's **battery usage/battery policy** to **Unrestricted/Not restricted** to prevent the system from killing background tasks

### 4. Start Using

1. Return to the "Chat" page
2. Enter your task description in the input box, for example:
   - "Open QQ"
   - "Open QQ then open xxx group"
   - "Search for milk tea on Meituan"
   - "Open WeChat and send a message to Zhang San"
3. Or use **Quick Phrases** to send with one click
4. Click the "Send" button
5. AI will automatically analyze the screen and perform operations; you can **Pause** or **Stop** the task at any time

### 5. Using Memory Space

1. Go to the "Memory Space" page
2. Upload app screenshots and tag page numbers
3. Add natural language descriptions to tell the model your app layout habits

## Supported Operations

- **Launch**: Launch an app
- **Tap**: Tap screen coordinates
- **Type**: Input text
- **Swipe**: Swipe the screen
- **Back**: Go back to previous page
- **Home**: Return to home screen
- **Long Press**: Long press
- **Double Tap**: Double tap
- **Wait**: Wait

## Notes

1. **Accessibility Service**: The app requires accessibility service permission to work properly, please make sure it's enabled
2. **Screenshot Function**: Requires Android 11 or higher, may not work on lower versions
3. **Emulator Limitations**: Screenshot function may not work properly when running on Android emulators, it's recommended to test on real devices
4. **Network Connection**: Stable network connection is required to access AutoGLM API
5. **API Costs**: Using AutoGLM API may incur costs, please check Zhipu AI platform pricing information

## FAQ

### Q: Why can't I get screenshots?

A: Please ensure:
- Android version is 11 (API 30) or higher
- Accessibility service is enabled
- If on an emulator, screenshot function may not work properly

### Q: Why did the task execution fail?

A: Possible reasons:
- Unstable network connection
- Invalid API Key or insufficient balance
- Screen content is too complex for AI to recognize

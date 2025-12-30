# MemoGLM - Inspiration Secondary Creation of AutoGLM Assistant

English | [中文](README.md)

> 📺 **Demo Video**: [Watch MemoGLM Deep Dive Demo](http://xhslink.com/o/6lvO6B99OjC)

This project is a **deep secondary creation (innovation)** based on [Open-AutoGLM-Android](https://github.com/THUDM/Open-AutoGLM-Android), designed for the "AutoGLM Inspiration Secondary Creation Development" competition.

Building upon the original AutoGLM, MemoGLM introduces two core architectural upgrades: **Dual Model Pipeline** and **Memory Space**, along with a **Brand New UI Design** and smarter **Task Flow Control**, further expanding the boundaries of Agent applications and making the model better understand your phone usage habits.

## 🌟 Core Innovation Features

### 1. 🧠 Dual Model Pipeline

MemoGLM pioneers a "Planning-Execution" separated dual-model collaboration mechanism, significantly improving the success rate and stability of complex tasks.

- **🤝 Role Collaboration**:
  - **Planning Model (GLM-4.6V)**: Acts as the "Brain", responsible for high-level cognition and decision-making. It analyzes intent and generates detailed step-by-step plans when the user sends the first instruction. If execution fails, it re-intervenes to analyze the error and dynamically update the plan.
  - **Execution Model (AutoGLM-Phone-9B)**: Acts as the "Hands", focusing on specific operations for the current step (tapping, swiping, typing, etc.), ensuring faster response and more precise actions.
- **⚙️ Independent Configuration**:
  - Users can configure parameters for the Planning Model and Execution Model separately in the `ModelConfig` page.
  - Supports independent URL validation to ensure stable connections for both models, meeting deployment needs in different network environments.
- **🔄 Smart Dynamic Planning**:
  - The system is no longer a rigid one-way execution but possesses "self-correction" capabilities. When encountering unknown interfaces or operation failures, the Planning Model re-evaluates based on the current screenshot and generates a new path to ensure continuous progress toward the goal.

### 2. 💾 Memory Space

To make the Agent a truly "personal" assistant, we built Memory Space, endowing MemoGLM with personalized long-term memory capabilities.

- **🗺️ Personalized Interface Understanding**:
  - Supports users in uploading app screenshots (e.g., home screen layout, specific app interfaces).
  - **Multi-Page Tagging**: Users can tag page numbers for multiple screenshots separately, helping the large model build a "spatial map" of the user's phone to precisely understand the specific location of app icons (e.g., "My WeChat is on the top right of the second page").
- **🗣️ Natural Language Memory Implantation**:
  - Users can describe memories using natural language, such as "My notepad contains a shopping list" or "Always click recommend when opening Bilibili".
  - **On-Demand Retrieval**: The model automatically retrieves and calls upon these memory details when executing relevant tasks, realizing true personalized customization without repeating instructions every time.
- **🗂️ Structured Memory Management**:
  - Memory summaries include folders, tags, and notes, facilitating user classification and management.
  - Disabled traditional row/column modes in favor of a more intuitive, semantic management approach.

### 3. 🎨 Global Visual Redesign
- **High-End Rounded Card Style**: Home and Chat UI completely refreshed with a unified rounded card design language for visual pleasure.
- **New Interaction Components**:
  - Top: Summary Card + Status Pill, displaying real-time task progress and model status.
  - Bottom: Rounded Input Bar + Localized Navigation for smoother operation.
- **Architecture/Theme Optimization**: Adjusted theme colors and optimized color schemes to ensure a highly unified style across Navigation, Settings, and other pages.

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

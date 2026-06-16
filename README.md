
<!-- https://github.com/othneildrew/Best-README-Template -->

<a id="readme-top"></a>

<div align="center">

![GitHub commit activity](https://img.shields.io/github/commit-activity/m/m-GDEV/SlopAIProjects)
[![Contributors](https://img.shields.io/github/contributors/m-GDEV/SlopAIProjects.svg)](https://github.com/m-GDEV/SlopAIProjects/graphs/contributors)
[![Forks](https://img.shields.io/github/forks/m-GDEV/SlopAIProjects.svg?style=flat)](https://github.com/m-GDEV/SlopAIProjects/network/members)
![GitHub Repo stars](https://img.shields.io/github/stars/m-GDEV/SlopAIProjects?style=flat&link=https%3A%2F%2Fgithub.com%2Fm-GDEV%2FSlopAIProjects%2Fstargazers)
[![Issues](https://img.shields.io/github/issues/m-GDEV/SlopAIProjects.svg)](https://github.com/m-GDEV/SlopAIProjects/issues)
[![MIT License](https://img.shields.io/github/license/m-GDEV/SlopAIProjects.svg)](https://github.com/m-GDEV/SlopAIProjects/blob/master/LICENSE.txt)

</div>

<!-- PROJECT LOGO -->
<br />
<div align="center">
  <a href="https://github.com/m-GDEV/SlopAIProjects">
    <img src="" alt="Logo" width="200" height="200">
  </a>

<h3 align="center">SlopAIProjects</h3>

  <p align="center">
    A collection of vibe-coded slop projects built with AI pair programming
    <br />

</div>

<!-- TABLE OF CONTENTS -->
#### Table of Contents
* [About The Project](#about-the-project)
    * [Why I Created This Project](#why-i-created-this-project)
    * [Features](#features)
    * [Technologies Used](#technologies-used)
* [Development]
    * [Installation](#installation)
    * [Folder Structure](#folder-structure)
    * [Contributing](#contributing)
* [Contact](#contact)
* [Acknowledgements](#acknowledgements)
* [License](#license)

<!-- ABOUT THE PROJECT -->
## About The Project

A monorepo of small, utility-first projects created through AI-assisted development (vibe-coding). Each sub-project is self-contained and built with minimal dependencies.

Currently includes:
- **[SleepFade](./SleepFade/)** — An Android app that gradually fades media volume to zero over a configurable duration as you fall asleep, then locks the screen. Features 3 fade curves (Linear, Exponential, Logarithmic), real-time volume histogram visualization, foreground service, and Material You theming.


<div align="center">
    <img alt="Demo Video" src="" />
</div>

### Why I Created This Project
I enjoy building small, practical tools using AI pair programming. This repo is a dumping ground for those experiments — a way to explore ideas quickly without over-engineering. vibe-coding lets me iterate fast and focus on what matters: working software.

### Features
* **SleepFade**: Fade media volume to 0 over configurable duration (5m–60m + fine-tune slider)
* **SleepFade**: 3 fade curves — Linear, Exponential, Logarithmic
* **SleepFade**: Real-time volume histogram visualization
* **SleepFade**: Foreground service continues fade even if you leave the app
* **SleepFade**: Screen auto-lock on fade completion (optional Device Admin)
* **SleepFade**: Volume guards — warns if below 30%, prevents fade at 0%
* Zero third-party SDKs — pure Android SDK throughout
* Material You dynamic colors + dark mode (Android 12+)


### Technologies Used 
<img src="https://img.shields.io/badge/-Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white"/> <img src="https://img.shields.io/badge/-Android-34A853?style=flat&logo=android&logoColor=white"/> <img src="https://img.shields.io/badge/-Android Studio-3DDC84?style=flat&logo=androidstudio&logoColor=white"/> <img src="https://img.shields.io/badge/-Gradle-02303A?style=flat&logo=gradle&logoColor=white"/> <img src="https://img.shields.io/badge/-Python-3776AB?style=flat&logo=python&logoColor=white"/> <img src="https://img.shields.io/badge/-Git-F05032?style=flat&logo=git&logoColor=white"/> <img src="https://img.shields.io/badge/-GitHub-181717?style=flat&logo=github&logoColor=white"/> 


## Development

### Installation
* Clone the repo:
```bash
git clone https://github.com/m-GDEV/SlopAIProjects.git
```
* For SleepFade, build and install:
```bash
cd SleepFade && ./gradlew installDebug
```
Requires Android SDK (API 34, min API 26).


### Folder Structure
```
SlopAIProjects/
├── LICENSE                 # GPL-3.0
├── README.md               # You are here
└── SleepFade/              # Android fade-out app
    ├── app/src/main/
    │   ├── AndroidManifest.xml
    │   ├── java/com/sleepfade/app/
    │   │   ├── MainActivity.kt
    │   │   ├── FadeService.kt
    │   │   ├── VolumeHistogramView.kt
    │   │   └── SleepFadeDeviceAdminReceiver.kt
    │   └── res/
    │       ├── layout/activity_main.xml
    │       ├── values/themes.xml
    │       └── xml/device_admin_policies.xml
    ├── build.gradle.kts
    ├── settings.gradle.kts
    └── gradle.properties
```

### Contributing

Contributions are what make the open source community such an amazing place to learn, inspire, and create. Any contributions you make are **greatly appreciated**.

If you have a suggestion that would make this better, please fork the repo and create a pull request. You can also simply open an issue with the tag "enhancement".
Don't forget to give the project a star! Thanks again!

1. Fork the Project on Github
2. Create your Feature Branch (`git checkout -b feature/AmazingFeature`)
3. Commit your Changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the Branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request on Github
 

### Top contributors:

<a href="https://github.com/m-GDEV/SlopAIProjects/graphs/contributors">
  <img src="https://contrib.rocks/image?repo=m-GDEV/SlopAIProjects" alt="contrib.rocks image" />
</a>

<!-- CONTACT -->
## Contact
Musa Ahmed - [musaa.ahmed7@gmail.com](mailto:musaa.ahmed7@gmail.com)

Project Link: [https://github.com/m-GDEV/SlopAIProjects](https://github.com/m-GDEV/SlopAIProjects)

<!-- ACKNOWLEDGMENTS -->
## Acknowledgments

* [Best-README-Template: for this cool template](https://github.com/othneildrew/Best-README-Template)
* [Best-README-Template](https://github.com/othneildrew/Best-README-Template)
* [OpenCode](https://opencode.ai)


<!-- LICENSE -->
## License

Distributed under the GNU General Public License v3.0. See `LICENSE` for more information.

<p align="right">(<a href="#readme-top">back to top</a>)</p>

---

<sup>README version 100</sup>

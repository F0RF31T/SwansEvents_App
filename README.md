# SwansEvents

SwansEvents (aka Seek)is an Android local events finder and planner.

## Features

- User registration, login and logout using Firebase Authentication.
- Discover UK events using the Data Thistle API.
- Search and filter events by category, location and date.
- View event details, venues and event images.
- Save and remove events from saved events.
- Add booked events to a personal schedule.
- Schedule event reminders through notifications.
- View event locations and get directions using Google Maps.
- Manage profile information and event interests.
- Share event details with other people.
- View event-day weather forecasts using Open-Meteo.

## Technologies

- Kotlin
- Android Studio
- XML layouts
- Firebase Authentication
- Data Thistle API
- Open-Meteo API
- Google Maps
- Material Design

## Requirements

- Android Studio
- Android SDK 35
- JDK compatible with the project's Gradle configuration
- Firebase project configuration
- Data Thistle API token

## Setup

1. Clone this repository and open the project in Android Studio.
2. Add your Firebase configuration file named `google-services.json`
   inside the `app` directory.
3. Create or edit `local.properties` in the project root.
4. Add your Data Thistle API token:

   DATATHISTLE_TOKEN=your_api_token_here

5. Sync the project with Gradle.
6. Build and run the application on an Android emulator or compatible device.

USER_DO_NOT_IGNORE ------ Do not commit API tokens or private configuration files to GitHub.

## APIs

- **Data Thistle:** Provides event search and event information.
- **Open-Meteo:** Provides event-day weather forecasts.

## Platform

The application targets Android SDK 35 and supports a minimum SDK of 24.

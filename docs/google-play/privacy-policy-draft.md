# Liquid Privacy Policy

**Status: draft — do not publish until the contact details and hosting URL are confirmed.**  
**Last updated:** 18 December 2026

Liquid is an Android application for phones, tablets and Android TV. This notice describes the data practices visible in the current application and its Cloudflare account/synchronization backend.

## Data we process

### Google account and Liquid account
When you choose to sign in, Google provides an account identifier and, where available, your verified email address and profile name. Liquid uses these details to create and authenticate your Liquid account. The app stores OAuth refresh tokens on your device using its secure token store. The backend stores the Google identity association, account identifier, optional display name and session records. Refresh tokens stored by the backend are hashed.

### Device and synchronization data
When you connect a Liquid account, the service processes a device identifier, device name/model, platform, session timestamps and data you choose to synchronize. This can include favorites and favorite groups, playback progress, watched episode state, profile display name, and supported app preferences such as theme, player, subtitle, font, home layout and manually selected weather city/coordinates. Sync data is associated with your Liquid account so it can be shared across your devices.

### YouTube
YouTube access is optional and is requested separately only when you choose to connect YouTube. The app requests read-only YouTube access to show recommendations and subscription uploads. The app uses this authorization to query the YouTube Data API. YouTube access tokens are stored on your device; YouTube subscription and video data are fetched for display and cached locally. They are not part of Liquid's account synchronization payload.

### Weather and approximate location
The weather feature can estimate a coarse location from your public IP address using an IP geolocation provider, then request weather information from Open-Meteo using approximate coordinates. You may instead choose a city manually. Manual city and coordinates may be synchronized to your Liquid account when account sync is enabled. The app does not request Android precise or approximate location permission for this feature.

### Local media and app data
The app may access audio files you select or make available through Android media permissions for local playback. Local media files are not uploaded to Liquid's account backend by the synchronization feature. Other local settings and cached content may remain on your device after you delete your Liquid account.

### Accessibility service on Android TV
The optional Home button service uses Android AccessibilityService only to filter the remote's Home key and open Liquid; holding Home opens Android Settings. After a reboot, it may bring Liquid to the foreground once during the first three minutes. It is not designed to read screen content, inspect text, collect accessibility events or transmit accessibility data. You can enable or disable it in Android Accessibility settings. The app provides an in-app disclosure before directing you to those settings.

## How we use data
We use the data above to authenticate your account, synchronize the data you select across your devices, display your profile, provide optional YouTube-based rows, provide weather information, maintain security sessions, and troubleshoot service operation.

## Sharing and service providers
Liquid sends account and synchronization requests to its Cloudflare Worker and D1 database service over HTTPS. Optional Google sign-in and YouTube features communicate with Google. Weather features communicate with the IP geolocation provider and Open-Meteo. These providers process data under their own terms and privacy policies. Liquid does not sell personal data and does not use the data for advertising in the current application.

## Data retention and deletion
You can request deletion of your Liquid account from the profile screen in the app. Account deletion removes the account's synchronized entities, devices, sessions, identity association and account records from the Liquid backend. Local app files, locally cached media and locally stored settings may remain on your device; remove them by clearing app data or uninstalling the app. Google account permissions are separate from Liquid account deletion and can be reviewed or revoked in your Google Account security settings.

For users who cannot access the app, an external account-deletion request page and support contact must be published before this policy is finalized. **[PUBLISHER: insert the verified account-deletion URL and support email here.]**

## Security
Data sent between the app and Liquid services is transmitted over HTTPS. Backend refresh tokens are stored as hashes. Access to account data is restricted by authenticated account sessions. No internet service can guarantee absolute security.

## Children
Liquid is not designed specifically for children and is not intended to knowingly collect personal information from children.

## Changes and contact
We may update this policy when the app's data practices change. The published policy must identify the developer and provide a monitored support contact.

**Developer:** Liquid  
**Support email:** [PUBLISHER: add verified support email before publication]  
**Privacy policy URL:** [PUBLISHER: add final public URL before submitting to Google Play]

# Google OAuth production verification preparation

## Current application scopes
- Base sign-in: `openid email profile`.
- Optional YouTube connection: `https://www.googleapis.com/auth/youtube.readonly`.
- Drive scope: removed from the application implementation; remove the obsolete `drive.file` entry from the Cloud Console Data Access configuration.

## Brand verification
Before submitting:
- Confirm the OAuth app name is Liquid and the logo matches the production app.
- Use a developer-controlled home page and privacy-policy URL.
- Verify every domain shown under Authorized domains in Google Search Console.
- Ensure support email and developer contact details are monitored and accurate.
- Publish the OAuth audience to Production when the consent screen and legal URLs are ready.

## YouTube scope review
Google may classify `youtube.readonly` as a sensitive scope. If the Console requests verification:
- Explain that it is optional and user-initiated.
- Explain that it is read-only and used only to show YouTube recommendations and the user's subscription uploads.
- Show that basic Google sign-in does not request the YouTube scope.
- Record a short video of the profile flow: connect YouTube, complete Google device authorization, then display the YouTube-based rows.
- Include test instructions and a production privacy-policy URL.

Do not claim that OAuth verification is complete until Google approves the submission. Moving the consent screen to Production does not itself approve sensitive scopes.

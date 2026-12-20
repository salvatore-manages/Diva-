# Diva OS

The Netlify project publishes the browser edition of Diva. The native Android project remains in `app/` and is not part of the web deploy.

The web edition includes sticker tasks, daily focus goals and streaks, an optional theme player, and AI-generated style and learning cards. Guests can browse the sample desk. Signed-in users save their private workspaces in Netlify Database; web accounts and data are separate from the Android app and its Firebase project.

Run `npm ci` to install dependencies and `npm test` for the workspace tests. For local browser development, run `netlify dev --port 8889`. Netlify Identity requires a deploy to test real account flows. Netlify applies the checked-in database migrations to deploys automatically.

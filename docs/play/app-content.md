# Play Console answers

Prepared answers for the Play Console, in the order it shows them under **App content** and **Store settings**.
Each answer has a one-line reason. Facts come from [`product-spec.md`](../product-spec.md) §6.
Play changes its forms often. If a question differs, answer from the facts, not from this list.

## App content

### Privacy policy

- **Answer:** `https://revolutiontech.ca/pelipack/privacy/`
- **Why:** The page is the policy in [`site/privacy/`](../../site/privacy/index.html), published by the Pages workflow. It must load before you submit.

### App access

- **Answer:** "All functionality is available without special access."
- **Why:** There is no sign-in, no account and no paywall.

### Ads

- **Answer:** No, the app does not contain ads.
- **Why:** The app has no ad SDK and no network access.

### Content rating (IARC questionnaire)

- **Email address:** the maintainer's contact email (IARC sends the certificate there; Play does not show it).
- **Category:** "All other app types" (not a game, social or news app). If the list offers "Utility, productivity, communication or other", choose that.
- **Answers:** No to every question.
  - Violence: No.
  - Sexuality or nudity: No.
  - Language (profanity): No.
  - Controlled substances (drugs, alcohol, tobacco): No.
  - Gambling or simulated gambling: No.
  - User interaction or communication (chat, user-generated content shared with others): No. The app has no network, and exports go only to a file the user picks.
  - Shares the user's location with others: No. The app does not use location.
  - Digital purchases: No. The app is free and has no in-app purchases.
  - Web browser or search engine: No.
- **Why:** The app only shows the user's own lists, and nothing leaves the device by itself.
- **Expected ratings:** Everyone (ESRB), PEGI 3, USK 0. Check the summary before you submit.

### Target audience and content

- **Target age groups:** 13–15, 16–17 and 18 and over. Do **not** select any group under 13.
- **Appeals to children:** No.
- **Why:** The app is not designed for children. Leaving out under-13 groups avoids the Families policy requirements. Teens stay included because the app is harmless for them.
- State, if the form asks, that the app is a general-purpose tool and is not designed for children.

### Data safety

- **Does your app collect or share any of the required user data types?** No.
- **Why:**
  - The app has no network permission and makes no network request, so no data reaches the developer or anyone else.
  - Data that stays on the device and is only processed there is not "collected" for this form (Play Help, answer 10787469).
  - The user's export to a file runs through the system file picker, started by the user, to a place the user chooses. The app does not send it.
  - Android Auto Backup is a system feature that saves to the user's own Google account. It is not the developer collecting data.
- **Skipped when nothing is collected:** "Is all data encrypted in transit?" and "Can users request that data is deleted?" Play does not ask them.
- **Account creation:** the app has no accounts. If asked, the answer is that users cannot create an account.
- Play shows "No data collected" on the listing. This matches the policy page.

### Government apps

- **Answer:** No.
- **Why:** The app is not made by or for a government.

### Financial features

- **Answer:** None (the app has no banking, loans, payments, crypto or trading features).
- **Why:** The app only stores packing lists.

### Health

- **Answer:** None (not a health or medical app).
- **Why:** "Medication" is only an example item in a packing list.

### News apps

- **Answer:** No.
- **Why:** The app has no news content.

### Advertising ID

- **Answer:** No, the app does not use the advertising ID.
- **Why:** The app has no ad or analytics code and no `AD_ID` permission.

## Store settings

| Field | Answer |
|---|---|
| App category | Travel & Local (see [`listing.md`](listing.md)) |
| Tags | See [`listing.md`](listing.md) |
| Contact email | The maintainer fills this in. **Play shows it publicly.** Use an address made for this app if you do not want your main one visible. |
| Website | `https://revolutiontech.ca/pelipack/` |
| Phone | Leave empty (optional) |

## Closed test plan

A personal developer account needs a closed test with at least 12 testers, opted in for 14 days in a row, before it can apply for production access.

1. Make a Google Group or an email list for the testers. Add at least 12 people, and a few more as a margin, because testers who leave reset the count.
2. In Play Console, "Testing" → "Closed testing", make a track, add the list as testers, and upload the first Android App Bundle (version 0.8.0).
3. Share the opt-in link with the testers. Each tester must open the link, accept, and install the app from Play.
4. Keep the testers opted in for 14 days. Ask them to open the app now and then. Do not publish a new track in the meantime unless needed.
5. Collect feedback as GitHub issues: `https://github.com/RevolutionTech/pelipack/issues`. Fix what testers find and upload new builds to the same track.

## Apply for production

After 14 days, Play Console asks three groups of questions. These outlines are for the maintainer to fill in with real numbers and words.

### About the closed test

- How many testers took part, and for how many days?
- How did you find the testers? (Example: friends, family and colleagues; shared the opt-in link.)
- How engaged were they? (Example: how many opened the app on several days; what share gave feedback.)
- What feedback did you get, and how many issues did testers report?
- What did you change after the feedback? (Name two or three real changes and the builds that contain them.)

### About the app

- What does the app do, and who is it for? (Packing lists with reusable templates, for people who travel.)
- What value does it give users? (Quick lists from templates, quantities from trip dates, fully offline.)
- How many installs do you expect in the first year? Give a modest, honest estimate.
- How do you plan to attract users? (Example: the store listing, friends, travel forums.) Do not promise paid promotion if you will not do it.

### Production readiness

- Did you fix the issues found in the test? List what is fixed and what stays open.
- Is the store listing, content rating, data safety form and privacy policy complete?
- Does the production build use the same signing and the same data format as the tested build? (Name the version.)
- What is your plan after launch? (Example: watch GitHub issues, release fixes as tagged versions.)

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

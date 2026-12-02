# Email to Quran Foundation — offline bundle permission

**To:** developers@quran.com
**Subject:** Permission request: free offline IndoPak 16-line Quran app (bundled content)

---

Assalamu alaikum,

I am the developer of **Al Quran**, a free Android app from Foxses Studio (package `com.foxses.quran`) that I would like to publish on Google Play. I am writing to ask for written permission to ship Quran Foundation content inside the app, because your Developer Terms (updated 20 November 2026) do not cover a build-time bundle.

**What the app does**
- Shows the Quran page by page in the IndoPak 16-line mushaf layout (548 pages), as printed in Bangladesh, India and Pakistan.
- Optional English or Bangla meaning under each ayah, surah search and a reading bookmark.
- Free, with no ads, no in-app purchases, no accounts and no analytics.
- Works fully offline. The app has no internet permission at all, so it is usable by readers with little or no data.

**What is bundled, downloaded once at build time from api.qurancdn.com**
- Text and line layout: `verses/by_page` with `mushaf=7` (IndoPak 16-line), word field `text_indopak_nastaleeq`, with `line_number` and `page_number`.
- Chapter metadata: `/chapters` (English and Bangla names).
- Font: `indopak-nastaleeq-waqf-lazim-v4.2.1.ttf`.
- Translations: Saheeh International (resource 20) and Taisirul Quran (resource 161).

The content is used only for display inside the app. Users cannot export it, and it is not offered as a dataset or in a public repository.

**Attribution**
The app shows "Quran data provided by Quran Foundation (quran.foundation)" in its credits, along with the font source and the name of each translation. I am happy to use any wording or placement you prefer.

**My questions**
1. May I distribute this content bundled inside the app for offline use? If so, under what conditions? For example, I could refresh the bundled data with every app update, or register the app in the Developer Console.
2. If bundling is not possible, could the app download through Content Sync once on first launch and then keep working offline without a weekly sync? Many readers rarely have internet.
3. For Saheeh International (20) and Taisirul Quran (161), does your permission cover their use, or should I contact the publishers directly? If directly, could you share the right contacts?
4. Are there any licence terms for the IndoPak Nastaleeq font that I should follow or display?

I can send the app (APK) or screenshots if that helps your review.

JazakAllahu khairan for Quran.com and for making this work possible.

Shahriar Fardows
Foxses Studio
support@foxses.com

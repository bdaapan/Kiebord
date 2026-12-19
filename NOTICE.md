# KieBoard

**KieBoard** is a modified version of **Kiebord (Borno CE)**, a free and open-source Android keyboard.

| | |
|---|---|
| Original project | https://github.com/JayedAhsan/Kiebord |
| Original authors / copyright holders | Jayed Ahsan and Codepotro (see the original repository) |
| This modified version | https://github.com/bdaapan/Kiebord |
| Modifications by | **Shahjalal Aapan** ([@bdaapan](https://github.com/bdaapan)) |
| Modifications copyright | Copyright (C) 2026 Shahjalal Aapan |
| License | GNU General Public License v3.0 — see [LICENSE](LICENSE) |

KieBoard is **not an official release** and is not affiliated with or endorsed by the original authors.
This program comes with ABSOLUTELY NO WARRANTY; it is free software, and you are welcome to
redistribute it under the terms of the GPL-3.0.

বাংলায়: KieBoard মূল **Kiebord (Borno CE)** কীবোর্ডের একটি পরিবর্তিত সংস্করণ। মূল কাজের স্বত্ব জায়েদ আহসান ও
Codepotro-র। পরিবর্তনগুলো করেছেন **শাহজালাল আপন** (Shahjalal Aapan)। লাইসেন্স একই — GPL-3.0।

## Modifications (GPL-3.0 §5(a)) — December 2026

- App renamed to **KieBoard**; application ID changed to `io.github.bdaapan.kieboard` (so it installs alongside the original).
- **English ⇄ Bangla translator** panel (Google ML Kit on-device translation) with its own input box,
  Gboard-style; Bangladeshi wording normalisation for translated Bangla.
- **Screenshot paste chip** and **image clipboard** (screenshots and copied images are kept in the clipboard panel,
  can be pinned; up to 50 unpinned images, 24-hour expiry), merged with text clips in newest-first order.
- **Translator engines and settings:** 16 languages; choose Google ML Kit (offline), Auto, Gemini, Google Translate API, ChatGPT, Grok or Groq; Idiomatic / Literal style;
  API Keys screen (user's own Gemini / Groq keys, stored encrypted on the device); Downloaded Languages screen
  (offline Bangla/English packs). Only the text typed in the translator box is ever sent to an online service.
- Borno Phonetic: alternative (non-dictionary) spellings are now offered as suggestions
  (e.g. `chata` → ছাতা / চাটা, `ami` → আমি / আমী).
- Changed default settings: vibrate on keypress, key popups, physical keyboard support, next-word prediction,
  glide typing and "make shortcuts secondary" are off by default; "remember suggestion choice" and "fast delete" are on.
- Build: per-ABI APK splits, test-release workflow.

Everything else is the work of the original authors. To see exactly what changed, compare this repository with
the original: https://github.com/JayedAhsan/Kiebord/compare/main...bdaapan:Kiebord:main

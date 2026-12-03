# **Dua Companion App — Product & Technical Documentation**

**Status:** Prototype Scope Defined (V1 / MVP)  
**Target Architecture:** Kotlin Multiplatform (KMP)  
**Document Purpose:** Captures the agreed product scope, functional requirements, visual UX/UI architecture, local storage strategy, relational data model, and implementation roadmap.

# **TL;DR**

* **Core Concept:** A visual, context-aware Dua companion app that automatically surfaces relevant Duas based on time of day and common everyday activities (tailored to Bangladesh), rather than forcing users to dig through long search lists.  
* **Content Model:** Hybrid — ships with verified pre-loaded Duas (Arabic text, transliteration, translation) and lets users add custom Duas via quick clipboard pasting and optional image/screenshot attachments.  
* **Organization:** Full custom tags, categories, and customizable activity cards from V1 (users can toggle default activities, create custom ones, assign custom card images, and link relevant Duas).  
* **Media & Offline Reliability:** V1 supports optional images copied into app-private internal storage so broken links never occur if the original photo is deleted from the gallery. Audio/voice notes are deferred to V2, with the database schema built to support them cleanly later.  
* **UI Flow & Roadmap Scope:** Complete 7-screen V1 UI flow (3 core screens for Home Dashboard, Dua Detail View, and Add/Edit Screen, plus 4 supporting screens for activity collections, card/tag management, library browsing, and offline backup/settings), with Swipeable Focus Reader and 2-Step Onboarding planned for V1.5/V2 UX additions.

# **1\. Product Vision & Problem Statement**

Standard Dua apps rely heavily on static lists and manual text search, which creates friction in everyday moments when a user wants the right Dua immediately.

This app replaces manual hunting with a **visual, dynamic companion**:

* Automatically highlights relevant Duas for the current time of day (e.g., morning wake-up, noon prayer time).  
* Organizes daily routines into visual activity cards common in Bangladesh (e.g., Eating, Prayer, Walking, Travelling/Journey, Sleeping).  
* Adapts to each user by allowing custom Duas, custom tags/categories, custom activities, and custom card imagery.

# **2\. Core Functional Requirements (MVP — V1)**

## **2.1 Hybrid Content Model**

* **Pre-loaded Starter Duas:** Ship with a curated set of essential Duas featuring verified Arabic text, transliteration, and trusted translations for immediate readability.  
* **User-Added Duas:**  
  * Effortless entry optimized for **clipboard pasting** (paste text from notes, messages, or articles).  
  * Optional **image attachment** support (e.g., screenshots of Duas or photos from books).

## **2.2 Dynamic Time-of-Day Discovery**

* Home screen detects the current time window and surfaces a prominent contextual card automatically.  
* Example triggers:  
  * **Morning / Wake-up:** Surfaces waking-up and morning remembrance Duas.  
  * **Noon / Prayer Time:** Surfaces prayer-related Duas automatically without requiring search.

## **2.3 Customizable Activity Cards (Bangladesh Context)**

* **Default Pre-configured Activities:**  
  * Eating  
  * Prayer  
  * Walking  
  * Travelling / Journey  
  * Sleeping  
* **Customization Controls:**  
  * **Select / Unselect:** Users can toggle default activities on or off to keep their dashboard clean and relevant.  
  * **Add Custom Activities:** Users can define new activities tailored to their own routine.  
  * **Link Relevant Duas:** Map one or more Duas (pre-loaded or custom) to any activity.  
  * **Custom Card Cover Image:** Attach a custom image to display visually on each activity card.

## **2.4 Custom Tags & Categories (V1 Requirement)**

* Supported from the initial release (instead of a flat list).  
* Many-to-many relationship between Duas and tags/categories/activities so a single Dua can appear under multiple contexts (e.g., both an activity and an emotional state or custom tag).

## **2.5 Media Handling & Local Storage Strategy**

* **V1 Scope (Images Only):** Optional image attachments for Duas (screenshots/photos) and custom activity card covers. Audio recording and voice notes are intentionally excluded from V1 to avoid premature complexity (recording permissions, audio playback state, and large file management).  
* **Broken-Link Prevention (App-Private Storage):**  
  * Do **not** store raw gallery URIs or external references directly.  
  * When a user picks an image, copy the file into the app's **private internal storage directory** and store only the internal file path in the database.  
  * This keeps the SQLite database lightweight while guaranteeing that attached screenshots and activity card images remain intact even if the user deletes the original file from their phone's main gallery.  
* **V2 Extensibility (Future Audio Support):**  
  * Store media references in a dedicated, type-tagged media table/structure (`local_path` \+ `media_type`) so extending from `IMAGE` to `AUDIO` / voice notes in a later release requires minimal schema changes.

# **3\. UI/UX & Screen Architecture**

## **3.1 Core V1 Screens (Primary Workflow)**

* 

| Screen | Primary Purpose | Key UI Components |
| :---- | :---- | :---- |
| **1\. Home Dashboard** | Visual, context-first hub for instant Dua access | Time-of-Day Hero Card (auto-updated for Morning, Noon/Prayer, etc.); Visual Activity Cards grid/list (with custom cover images); Activity customization button; Quick search bar & tag/category filter chips; Floating Action Button to add a Dua. |
| **2\. Dua Detail View** | Distraction-free reading and review | Verified Arabic text, transliteration, and translation; Attached screenshot/image viewer (if attached); Linked activity/tag/category chips; Bookmark toggle; Edit button; Future-ready space for audio player (V2). |
| **3\. Add / Edit Screen** | Fast creation and customization | Text input fields (Title, Arabic, Transliteration, Translation) optimized for clipboard paste; Category, tag, and activity multi-selector (with inline creation); Optional image picker button (copies file to internal storage). |

## **3.2 Supporting V1 Screens (Completing the Core Loop)**

* 

| Screen | Primary Purpose | Key UI Components |
| :---- | :---- | :---- |
| **4\. Activity Collection View** | Multi-Dua landing view opened when tapping an Activity Card (e.g., Travelling or Prayer) | Activity cover header; quick "+ Link Dua" action; vertical stack of linked Duas showing Arabic and translation previews that open the Detail View. |
| **5\. Activity & Tag Manager ("Customize Cards")** | Dedicated customization screen replacing cramped bottom sheets | Drag-to-reorder activity list with visibility toggles; Create Custom Activity form (name, custom cover photo picker, optional time-of-day slot); tag manager to rename or merge custom tags. |
| **6\. All Duas & Bookmarks Library (All Tab)** | Scannable master index for larger collections | Full-library search; filter chips (All, Bookmarked, Pre-loaded, My Custom, With Image); sorting by recently added or alphabetical order. |
| **7\. Settings & Backup Screen (Settings Tab)** | Offline preferences and data portability | Arabic/Bangla/English font size sliders; Time-of-Day window thresholds (e.g., Morning to Noon transition); app-private image storage usage stats; one-tap Export / Import Backup (ZIP bundling the SQLite database and internal image directory). |

## **3.3 High-Impact UX Screens (V1.5 / V2 Roadmap)**

* **8\. Swipeable Focus / Adhkar Reader:** Fullscreen horizontal card pager (e.g., "1 of 6") for reciting multi-Dua Morning, Evening, or Sleeping routines without navigating back and forth, featuring large typography, a tap-to-count badge (3x, 33x), and auto screen-wake lock.  
* **9\. 2-Step First-Launch Onboarding:** Quick initial setup where Step 1 lets users select which starter activities appear on Home (Eating, Prayer, Walking, Travelling, Sleeping) and Step 2 confirms preferred translation language (Bangla / English) and time-of-day preferences.

# **4\. Proposed Relational Database Schema**

Designed for a lightweight local SQL database (e.g., SQLDelight or Room KMP). Binary image blobs are never stored in the database — only internal storage paths.

## **4.1 Core Tables**

* **`duas`**  
  * `id` (Primary Key)  
  * `title` (Text)  
  * `arabic_text` (Text, nullable if image-only screenshot)  
  * `transliteration` (Text, nullable)  
  * `translation` (Text, nullable)  
  * `is_preloaded` (Boolean)  
  * `is_bookmarked` (Boolean, default false)  
  * `created_at` (Timestamp)  
  * `updated_at` (Timestamp)  
* **`activities`**  
  * `id` (Primary Key)  
  * `name` (Text — e.g., Eating, Prayer, Walking, Travelling, Sleeping)  
  * `is_default` (Boolean)  
  * `is_selected` (Boolean — controls visibility on Home Dashboard)  
  * `card_image_path` (Text, nullable — app-private internal path)  
  * `time_slot` (Text, nullable — e.g., `MORNING`, `NOON`, `EVENING`, `NIGHT` for dynamic dashboard surfacing)  
  * `sort_order` (Integer)  
* **`tags`**  
  * `id` (Primary Key)  
  * `name` (Text — custom categories, topics, or emotional states)  
  * `is_custom` (Boolean)  
* **`media_attachments`** *(V1: Images; V2-ready for Audio/Voice Notes)*  
  * `id` (Primary Key)  
  * `dua_id` (Foreign Key \-\> `duas.id`, ON DELETE CASCADE)  
  * `media_type` (Enum/Text — `IMAGE` in V1; extensible to `AUDIO` in V2)  
  * `local_path` (Text — relative path inside app-private storage)  
  * `created_at` (Timestamp)

## **4.2 Relationship (Join) Tables**

* **`dua_activities`** (Many-to-Many)  
  * `dua_id` (Foreign Key \-\> `duas.id`, ON DELETE CASCADE)  
  * `activity_id` (Foreign Key \-\> `activities.id`, ON DELETE CASCADE)  
  * Composite Primary Key: `(dua_id, activity_id)`  
* **`dua_tags`** (Many-to-Many)  
  * `dua_id` (Foreign Key \-\> `duas.id`, ON DELETE CASCADE)  
  * `tag_id` (Foreign Key \-\> `tags.id`, ON DELETE CASCADE)  
  * Composite Primary Key: `(dua_id, tag_id)`

# **5\. Scope Boundaries: V1 (MVP) vs. V2 (Future Roadmap)**

| Feature Area | V1 (MVP Prototype) | V2 (Future Extensions) |
| :---- | :---- | :---- |
| **Content** | Pre-loaded verified Duas \+ custom user Duas via text/clipboard | Backup/export, cloud sync, or community sharing |
| **Organization** | Custom tags, categories, and customizable BD activity cards | Smart reminders or location-based triggers |
| **Visuals & UX** | 7-screen architecture (Time-of-day hero card, activity cards with custom images, Activity Collection, Activity & Tag Manager, All Duas Library, Settings & Local ZIP Backup) | Swipeable Focus/Adhkar Reader, 2-Step Onboarding, and prayer-time API/calculation integration |
| **Media** | Optional images/screenshots copied to app-private storage | Audio file attachments & in-app voice note recording |

# **6\. Getting Started — Implementation Roadmap**

1. **Finalize Data Model & Storage Utility:** Implement the 6-table relational schema and a cross-platform helper that copies picked images into app-private storage (and cleans up orphaned files on deletion).  
2. **Sketch Basic Wireframes:** Draft layouts for the complete 7 V1 screens (Home Dashboard, Dua Detail View, Add/Edit Screen, Activity Collection View, Activity & Tag Manager, All Duas Library, and Settings & Backup Screen).  
3. **Initialize KMP Project:** Set up the Kotlin Multiplatform project structure with shared domain models, database driver, and repository layer.  
4. **Seed Pre-loaded Data:** Populate initial verified Duas and default Bangladesh daily activities (Eating, Prayer, Walking, Travelling/Journey, Sleeping).  
5. **Build Core UI & Iterate:** Implement the full 7-screen V1 flow, test image persistence after gallery deletion, and verify local ZIP backup/restore functionality alongside time-of-day switching behavior.


ATLAS WIKI — ANDROID UPDATE (FIXED)

What is included:
- A redesigned Android library screen with a professional Atlas Wiki look.
- Search through the existing Django REST API.
- Category chips based on real tags from /api/tags/.
- A fallback "Без категории" chip for articles that do not have tags.
- Full article detail screen opened by tapping a card.
- Comment list loaded from /api/comments/?article=<id>.
- Android 17 (API 37) local-network permission declaration and runtime request.

How to install into the existing project:
1. Close the running WikiMobile app (the emulator itself may stay on).
2. Extract this ZIP into the existing project root, for example:
   D:\WikiSystem_recovered
3. Allow Windows to replace the two files when asked.
4. Open the project in Android Studio and wait for Gradle sync.
5. Keep Django running on the computer at port 8000:
   python manage.py runserver 0.0.0.0:8000
6. Run the app. On Android 17, approve the local-network permission prompt.

Important:
- This update replaces only MainActivity.kt and AndroidManifest.xml.
- It does not replace the Django project, SQLite database, C# project, or existing articles.
- The emulator uses http://10.0.2.2:8000/ to reach the computer. ADB Reverse is not required. The Kotlin EditText property is corrected to isSingleLine.
- Category chips are populated from the tags already stored in Django. If your articles have no tags,
  the app offers "Без категории" until you add tags to articles in the website/admin panel.

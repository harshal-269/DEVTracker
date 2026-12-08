Extract into D:\DEVTracker. Replace matching files. In frontend/index.html, remove old favicon link(s) and replace the existing title with the following inside head:
<link rel="icon" type="image/x-icon" href="/devtracker.ico" />
<title>DEVTracker — Developer Analytics</title>
Do not replace the rest of index.html. Run npm run build and npm run lint in frontend. This patch is based on earlier supplied archives; full build and live testing not performed.

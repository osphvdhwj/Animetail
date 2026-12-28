# master-copy

Purpose: isolated feature work parallel to master.
Created from: master @ f27b46fd (2026-12-28)
Features being added:
  #7  Download queue sorting
  #10 Downloads Library
  #11 Tracker redesign

## Rules for this branch
- All #7/#10/#11 work happens here, not on master
- master stays reserved for APK build + APK fixes
- Do NOT push this branch's commits to master directly
- Merge back to master via user-approved merge when work is complete
  AND the APK build is verified green
- Until merge: master and master-copy develop independently

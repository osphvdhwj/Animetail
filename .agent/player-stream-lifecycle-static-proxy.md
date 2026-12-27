# Player stream lifecycle static proxy

## Stream playback identity and local resume follow-up (item 249)
Reviewed PlayerViewModel initialization, network-stream playlist construction/switching, MPV handoff, playback identity, resume persistence, synthetic episode progress suppression, and teardown.

Found a race: `prepareNetworkStream` assigned the new `networkStreamRequest` before PlayerActivity delivered `Event.SetVideo` to MPV. Until `onVideoHandedToPlayer` ran, `lastStartedPlaybackId` could still equal the previous video's playback ID. A lifecycle save in that window could attribute the previous video's `_pos` to the new local URI. The preparation path now clears `lastStartedPlaybackId` before setting the new stream request. Existing LocalVideoResumePolicy coverage confirms forced saves still require playback to have actually started.

Static source proxy: 12/12 applicable assertions passed:
- Normal Anime initialization clears network-stream session state and request.
- Network stream preparation resets the prior playback-start marker, normalizes playlist/index and stores active item.
- Playlist navigation force-saves the old local position before switching.
- PlayerActivity marks each new MPV handoff with a fresh playback ID; MPV restart marks that ID started before resume persistence.
- Resume writes require enabled preference, local URI and current playback-start identity.
- Synthetic network-stream episodes are excluded from Anime progress/history writes.
- Request headers/subtitles are mapped into the Video model.
- Real PlayerActivity teardown invalidates playback and releases the source-server lease.

No MPV, playback lifecycle, local document, URI-grant, device or process-death tests were executed. This is source-level verification only.

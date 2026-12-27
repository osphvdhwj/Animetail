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


## Pending episode-transition cancellation follow-up (item 249)
Inspected PlayerActivity initial-intent dispatch, onNewIntent routing, handleNetworkStreamIntent, episodeChangeJob lifecycle, PlayerViewModel.prepareNetworkStream/changeNetworkStreamEpisode, playbackId guards, local resume persistence, source-server lease comments and existing resume policies/tests.

Found a second transition race: an Anime episode-change job could still be resolving an episode/hoster when a network-stream request arrived. handleNetworkStreamIntent previously launched prepareNetworkStream without cancelling that job. A late episode/hoster result could then replace the newly requested stream. The old playback also remained active during stream preparation.

The shared stream handoff now saves current playback progress, cancels and clears the pending episodeChangeJob, cancels hoster-link resolution, pauses the old playback, then starts network-stream preparation. Both serialized in-app requests and external media intents converge on this helper.

Static source proxy: 8/8:
- Progress save precedes transition cancellation.
- Pending episodeChangeJob is cancelled and cleared before stream preparation.
- Hoster resolution is cancelled before stream preparation.
- Previous playback is paused before stream preparation.
- External and internal stream intent branches converge on handleNetworkStreamIntent.
- Existing playbackId guards remain unchanged.
- Local resume persistence remains restricted to local content/file URIs and started playback.
- Changelog records the behavior change.

No Gradle/JUnit, Android lifecycle, MPV, rapid-intent stress, device or source-server runtime tests were run. Static source verification only.

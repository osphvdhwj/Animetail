package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerEntry
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities
import eu.kanade.tachiyomi.data.track.TrackerManager

internal data class AniListActions(
    val updateEntry: (Int, Boolean, String?, Int?, Float?, String?, String?, Boolean?) -> Unit,
    val deleteEntry: (Int, Boolean) -> Unit,
    val refresh: () -> Unit,
    val scoreFormat: String = "POINT_100",
)
private enum class AniListSort(val label: String) { TITLE("Title A–Z"), SCORE("Score high → low"), PROGRESS("Progress high → low") }

@Composable
internal fun AniListWorkspace(capability: TrackerProviderCapabilities, snapshot: LocalTrackerSnapshot, actions: AniListActions, modifier: Modifier = Modifier) {
    LaunchedEffect(Unit) { actions.refresh() }
    val entries = remember(snapshot.entries) { snapshot.entries.mapNotNull { e -> e.providers.firstOrNull { it.trackerId == TrackerManager.ANILIST }?.let { e to it } } }
    var manga by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("ALL") }
    var sort by remember { mutableStateOf(AniListSort.TITLE) }
    var filterOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<LocalTrackerEntry?>(null) }
    val visible = remember(entries, manga, query, status, sort) {
        val filtered = entries.filter { (e,p) -> (e.mediaType == "MANGA") == manga && (query.isBlank() || e.title.contains(query,true)) && (status == "ALL" || p.status.equals(status,true)) }
        when(sort) { AniListSort.TITLE -> filtered.sortedBy { it.first.title.lowercase() }; AniListSort.SCORE -> filtered.sortedByDescending { it.second.score }; AniListSort.PROGRESS -> filtered.sortedByDescending { it.second.progress } }
    }
    Column(modifier.fillMaxSize().padding(horizontal=16.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical=12.dp), verticalAlignment=Alignment.CenterVertically) {
            Text("AniList", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.SemiBold, modifier=Modifier.weight(1f))
            TextButton(onClick=actions.refresh) { Text("Refresh") }
        }
        if (!capability.loggedIn) Text("Connect AniList in Tracking settings to view your lists.") else {
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) { FilterChip(!manga,{manga=false},label={Text("Anime")}); FilterChip(manga,{manga=true},label={Text("Manga")}) }
            OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),singleLine=true,label={Text("Search loaded list")})
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.End) {
                Box { TextButton(onClick={filterOpen=true}) { Text("Status: "+status) }; DropdownMenu(filterOpen,{filterOpen=false}) { listOf("ALL","CURRENT","COMPLETED","PAUSED","DROPPED","PLANNING","REPEATING").forEach { DropdownMenuItem(text={Text(it)},onClick={status=it;filterOpen=false}) } } }
                Box { TextButton(onClick={sortOpen=true}) { Text(sort.label) }; DropdownMenu(sortOpen,{sortOpen=false}) { AniListSort.entries.forEach { DropdownMenuItem(text={Text(it.label)},onClick={sort=it;sortOpen=false}) } } }
            }
            if (visible.isEmpty()) Text("No AniList entries",Modifier.padding(vertical=24.dp)) else LazyColumn(verticalArrangement=Arrangement.spacedBy(4.dp),contentPadding=PaddingValues(bottom=20.dp)) {
                items(visible,key={it.first.id}) { (entry,provider) ->
                    Row(Modifier.fillMaxWidth().clickable { selected=entry }.padding(vertical=6.dp),verticalAlignment=Alignment.CenterVertically) {
                        AsyncImage(entry.coverUrl,null,Modifier.size(48.dp,66.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) { Text(entry.title,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.Medium); Text(provider.status,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant); Text(provider.progress.toInt().toString()+"/"+provider.totalUnits,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text(scoreLabel(scoreForFormat(provider.score,actions.scoreFormat),actions.scoreFormat),style=MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.45f))
                }
            }
        }
    }
    selected?.let { e ->
        AniListEditDialog(e,actions.scoreFormat,{selected=null},{s,p,sc,st,en,priv -> val id=e.providers.first { it.trackerId==TrackerManager.ANILIST }.remoteId.toInt(); actions.updateEntry(id,e.mediaType!="MANGA",s,p,sc,st,en,priv); selected=null },{ val id=e.providers.first { it.trackerId==TrackerManager.ANILIST }.remoteId.toInt(); actions.deleteEntry(id,e.mediaType!="MANGA"); selected=null })
    }
}

@Composable
private fun AniListEditDialog(entry: LocalTrackerEntry, scoreFormat: String, dismiss: () -> Unit, save: (String,Int,Float,String?,String?,Boolean?) -> Unit, delete: () -> Unit) {
    var status by remember(entry.id) { mutableStateOf(entry.status) }
    var progress by remember(entry.id) { mutableStateOf(entry.progress.toInt().toString()) }
    var score by remember(entry.id) { mutableFloatStateOf(scoreForFormat(entry.score,scoreFormat)) }
    var start by remember(entry.id) { mutableStateOf("") }
    var end by remember(entry.id) { mutableStateOf("") }
    var private by remember(entry.id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val anime=entry.mediaType!="MANGA"
    AlertDialog(onDismissRequest=dismiss,title={Text(entry.title,maxLines=2,overflow=TextOverflow.Ellipsis)},text={
        Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) { AsyncImage(entry.coverUrl,null,Modifier.size(48.dp,66.dp)); Spacer(Modifier.width(10.dp)); Column { Text(if(anime) "AniList · Anime" else "AniList · Manga",style=MaterialTheme.typography.labelMedium); Box { TextButton(onClick={menu=true}) { Text(status) }; DropdownMenu(menu,{menu=false}) { listOf("CURRENT","REPEATING","COMPLETED","PAUSED","DROPPED","PLANNING").forEach { DropdownMenuItem(text={Text(it)},onClick={status=it;menu=false}) } } } } }
            Row(verticalAlignment=Alignment.CenterVertically) { Text("Progress",Modifier.weight(1f)); TextButton(onClick={progress=((progress.toIntOrNull()?:0)-1).coerceAtLeast(0).toString()}) { Text("−") }; OutlinedTextField(progress,{progress=it.filter(Char::isDigit)},Modifier.width(76.dp),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)); TextButton(onClick={progress=((progress.toIntOrNull()?:0)+1).toString()}) { Text("+") } }
            Row(verticalAlignment=Alignment.CenterVertically) { Text("Score",Modifier.weight(1f)); TextButton(onClick={score=(score-scoreStep(scoreFormat)).coerceAtLeast(0f)}) { Text("−") }; Text(scoreLabel(score,scoreFormat),Modifier.width(52.dp)); TextButton(onClick={score=(score+scoreStep(scoreFormat)).coerceAtMost(scoreMax(scoreFormat))}) { Text("+") } }
            OutlinedTextField(start,{start=it},label={Text("Start date YYYY-MM-DD")},singleLine=true)
            OutlinedTextField(end,{end=it},label={Text("Finish date YYYY-MM-DD")},singleLine=true)
            Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(private,{private=it}); Text("Set private") }
            TextButton(onClick={confirmDelete=true}) { Text("Remove from AniList") }
            val url = "https://anilist.co/" + (if(anime) "anime/" else "manga/") + entry.providers.first { it.trackerId==TrackerManager.ANILIST }.remoteId
            TextButton(onClick={ uriHandler.openUri(url) }) { Text("Open in AniList") }
        }
    },confirmButton={TextButton(onClick={save(status,progress.toIntOrNull()?:0,score,start.takeIf{it.isNotBlank()},end.takeIf{it.isNotBlank()},true.takeIf{private})}) { Text("Save") }},dismissButton={TextButton(onClick=dismiss) { Text("Cancel") }})
    if(confirmDelete) AlertDialog(onDismissRequest={confirmDelete=false},title={Text("Remove from AniList?")},confirmButton={TextButton(onClick=delete){Text("Remove")}},dismissButton={TextButton(onClick={confirmDelete=false}){Text("Cancel")}})
}
private fun scoreMax(f:String)=when(f){"POINT_10","POINT_10_DECIMAL"->10f;"POINT_5"->5f;"POINT_3"->3f;else->100f}
private fun scoreStep(f:String)=if(f=="POINT_10_DECIMAL").5f else 1f
private fun scoreForFormat(s:Double,f:String)=when(f){"POINT_10","POINT_10_DECIMAL"->(s/10.0).toFloat();"POINT_5"->(s/20.0).toFloat();"POINT_3"->(s/100.0*3.0).toFloat();else->(s*10.0).toFloat()}
private fun scoreLabel(s:Float,f:String)=if(f=="POINT_3") listOf("—","😦","😐","😊")[s.toInt().coerceIn(0,3)] else if(f=="POINT_10_DECIMAL") "%.1f".format(s) else s.toInt().toString()

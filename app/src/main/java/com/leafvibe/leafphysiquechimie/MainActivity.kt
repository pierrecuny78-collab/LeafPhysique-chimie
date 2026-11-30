package com.leafvibe.leafphysiquechimie

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.*

private val Night = Color(0xFF0F1B2B)
private val Panel = Color(0xFF192A3D)
private val Yellow = Color(0xFFFACC15)

private data class Entry(
    val id: Long, val title: String, val category: String, val formula: String,
    val explanation: String, val kind: String = "Formule", val favorite: Boolean = false
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("leafphysiquechimie", MODE_PRIVATE)
        val incomingShare = if (intent?.action == Intent.ACTION_SEND && intent?.type == "text/plain") intent?.getStringExtra(Intent.EXTRA_TEXT) else null
        if (incomingShare != null) setIntent(Intent(this, MainActivity::class.java))
        setContent {
            var entries by remember {
                val arr = runCatching { JSONArray(prefs.getString("entries", "[]")) }.getOrElse { JSONArray() }
                val loaded = mutableListOf<Entry>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    loaded += Entry(o.optLong("id", i.toLong()), o.optString("title"), o.optString("category"),
                        o.optString("formula"), o.optString("explanation"), o.optString("kind", "Formule"), o.optBoolean("favorite"))
                }
                val initial = (if (prefs.contains("entries")) loaded else samples()).toMutableList()
                if (incomingShare != null) {
                    val payload = runCatching { JSONObject(incomingShare) }.getOrNull()
                    val sharedTitle = payload?.optString("title").orEmpty().ifBlank { "Élément partagé" }
                    val sharedFormula = payload?.optString("formula").orEmpty().ifBlank { payload?.optString("expression").orEmpty().ifBlank { incomingShare } }
                    val sharedExplanation = payload?.optString("explanation").orEmpty().ifBlank { "Importé depuis une autre application LeafVibe." }
                    initial.add(Entry(System.currentTimeMillis(), sharedTitle, "Depuis LeafMath", sharedFormula, sharedExplanation, "Formule"))
                }
                mutableStateOf(initial.toList())
            }
            fun save(list: List<Entry>) {
                val arr = JSONArray()
                list.forEach { e -> arr.put(JSONObject().put("id",e.id).put("title",e.title).put("category",e.category)
                    .put("formula",e.formula).put("explanation",e.explanation).put("kind",e.kind).put("favorite",e.favorite)) }
                prefs.edit().putString("entries",arr.toString()).apply()
                entries = list
            }
            LaunchedEffect(incomingShare) { if (incomingShare != null) save(entries) }
            LeafScienceScreen(entries, ::save)
        }
    }
}

private fun samples() = listOf(
    Entry(1,"Vitesse moyenne","Mécanique","v = d / Δt","Distance parcourue divisée par la durée. Unité SI : m/s. Pour passer en km/h, multiplier par 3,6."),
    Entry(2,"Deuxième loi de Newton","Mécanique","ΣF = m × a","La résultante des forces est égale à la masse multipliée par l'accélération."),
    Entry(3,"Énergie cinétique","Énergie","Ec = ½ × m × v²","m en kg, v en m/s et énergie en joules."),
    Entry(4,"Puissance électrique","Électricité","P = U × I","P en watts, U en volts et I en ampères."),
    Entry(5,"Loi d'Ohm","Électricité","U = R × I","La tension est égale à la résistance multipliée par l'intensité."),
    Entry(6,"Quantité de matière","Chimie","n = m / M","n en mol, m en grammes et M en g/mol."),
    Entry(7,"Concentration molaire","Chimie","C = n / V","C en mol/L si n est en mol et V en litres. Convertir les mL en L."),
    Entry(8,"pH","Chimie","pH = −log₁₀([H₃O⁺])","Pour une solution aqueuse diluée, la concentration est exprimée en mol/L."),
    Entry(9,"Conservation de la masse","Chimie","m(réactifs) = m(produits)","Dans un système fermé, les atomes sont conservés au cours de la transformation."),
    Entry(10,"Masse volumique","Matière","ρ = m / V","La masse volumique s'exprime en kg/m³ dans le système international."),
    Entry(11,"Énergie potentielle","Énergie","Ep = m × g × h","Près de la surface terrestre, g vaut environ 9,81 m/s²."),
    Entry(12,"Démarche expérimentale","Méthode","Observer → Hypothèse → Protocole → Mesure → Conclusion","Identifier les grandeurs, choisir un instrument adapté et noter les unités.","Méthode"),
    Entry(13,"Mesurer un pH","Expérience","Papier pH ou pH-mètre","Rincer la sonde entre deux mesures. Porter lunettes et gants selon les produits utilisés.","Expérience"),
    Entry(14,"Identifier un gaz","Expérience","O₂ : bûchette incandescente • CO₂ : eau de chaux","Réaliser les tests en petite quantité et sous supervision adaptée.","Expérience")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LeafScienceScreen(entries: List<Entry>, onSave: (List<Entry>) -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf("Accueil") }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Entry?>(null) }
    var categoryFilter by remember { mutableStateOf("Tout") }
    var favOnly by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var editId by remember { mutableStateOf<Long?>(null) }
    var title by remember { mutableStateOf("") }
    var formula by remember { mutableStateOf("") }
    var explanation by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Mes fiches") }
    var kind by remember { mutableStateOf("Cours") }

    var calcInput by remember { mutableStateOf("2+2") }
    var calcOutput by remember { mutableStateOf("") }
    var calcError by remember { mutableStateOf("") }
    var distance by remember { mutableStateOf("100") }
    var duration by remember { mutableStateOf("9.58") }
    var mass by remember { mutableStateOf("2") }
    var accel by remember { mutableStateOf("9.81") }
    var voltage by remember { mutableStateOf("12") }
    var current by remember { mutableStateOf("2") }
    var chemFormula by remember { mutableStateOf("H2O") }
    var molarOutput by remember { mutableStateOf("") }
    var unitValue by remember { mutableStateOf("1") }
    var unitFrom by remember { mutableStateOf("km/h") }
    var unitTo by remember { mutableStateOf("m/s") }
    var unitOutput by remember { mutableStateOf("") }

    val categories = listOf("Tout") + entries.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val visible = entries.filter { e ->
        (categoryFilter == "Tout" || e.category == categoryFilter) && (!favOnly || e.favorite) &&
            (query.isBlank() || listOf(e.title,e.category,e.formula,e.explanation).any { it.contains(query,true) })
    }

    MaterialTheme(colorScheme = darkColorScheme(primary=Yellow,background=Night,surface=Panel)) {
        Scaffold(containerColor=Night, topBar={
            Column(Modifier.fillMaxWidth().padding(horizontal=16.dp,vertical=10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("LeafPhysiqueChimie",color=Color.White,fontSize=23.sp,fontWeight=FontWeight.Bold)
                        Text("Explorer • Comprendre • Expérimenter",color=Yellow,fontSize=11.sp)
                    }
                    Image(painterResource(R.drawable.ic_leafchem_brand),"Logo LeafPhysiqueChimie",Modifier.size(44.dp))
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(query,{query=it},Modifier.fillMaxWidth(),placeholder={Text("Rechercher cours, formule, notion…")},leadingIcon={Icon(Icons.Default.Search,null)},singleLine=true)
                Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                    listOf("Accueil","Physique","Chimie","Formules","Expériences","Outils").forEach { t ->
                        FilterChip(selected=tab==t,onClick={tab=t},label={Text(t)})
                    }
                }
            }
        }) { pad ->
            LazyColumn(Modifier.fillMaxSize().padding(pad),contentPadding=PaddingValues(16.dp),verticalArrangement=Arrangement.spacedBy(11.dp)) {
                item {
                    Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(15.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                            Text(if(selected==null) "ESPACE SCIENTIFIQUE" else selected!!.title.uppercase(),color=Yellow,fontWeight=FontWeight.Bold,fontSize=12.sp)
                            Text(selected?.formula ?: "Les sciences reliées dans un seul espace.",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.SemiBold)
                            Text(selected?.explanation ?: "Cours, calculs, formules, expériences et outils pratiques, même hors connexion.",color=Color(0xFFD4DFEA),fontSize=13.sp)
                            if(selected!=null) {
                                Text(selected!!.category+" • "+selected!!.kind,color=Yellow,fontSize=11.sp)
                                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick={calcInput=selected!!.formula;tab="Outils";selected=null}) { Text("Utiliser") }
                                    OutlinedButton(onClick={
                                        val payload=JSONObject().put("source","LeafPhysiqueChimie").put("title",selected!!.title)
                                            .put("formula",selected!!.formula).put("explanation",selected!!.explanation)
                                        val send=Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,payload.toString())
                                        context.startActivity(Intent.createChooser(send,"Partager vers une application LeafVibe"))
                                    }) { Icon(Icons.Default.Share,null);Text("Partager") }
                                    TextButton(onClick={selected=null}) { Text("Fermer") }
                                }
                            }
                        }
                    }
                }
                if(tab=="Accueil" || tab=="Outils") {
                    item { Heading("CALCULATEUR SCIENTIFIQUE") }
                    item {
                        Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
                            Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                OutlinedTextField(calcInput,{calcInput=it},Modifier.fillMaxWidth(),label={Text("Expression")},singleLine=true)
                                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                    listOf("sin(","cos(","sqrt(","pi","^","(",")").forEach { k -> OutlinedButton(onClick={calcInput+=k},contentPadding=PaddingValues(horizontal=9.dp,vertical=4.dp)){Text(k)} }
                                }
                                Button(onClick={val r=Calc.evaluate(calcInput);calcOutput=r.first;calcError=r.second},colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Night)) { Text("Calculer") }
                                if(calcOutput.isNotBlank()) Text("Résultat : "+calcOutput,color=Color.White,fontSize=20.sp)
                                if(calcError.isNotBlank()) Text(calcError,color=Color(0xFFFF8A80))
                                Text("Opérations, priorités, parenthèses, puissances, π, e, racines et trigonométrie en degrés.",color=Color.LightGray,fontSize=10.sp)
                            }
                        }
                    }
                    item { Heading("CONVERTISSEUR D'UNITÉS") }
                    item {
                        Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
                            Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                OutlinedTextField(unitValue,{unitValue=it},Modifier.fillMaxWidth(),label={Text("Valeur")},singleLine=true)
                                Row(horizontalArrangement=Arrangement.spacedBy(5.dp),verticalAlignment=Alignment.CenterVertically) {
                                    UnitButton(unitFrom,{unitFrom=it})
                                    Icon(Icons.Default.ArrowForward,null,tint=Yellow)
                                    UnitButton(unitTo,{unitTo=it})
                                }
                                Button(onClick={
                                    val v=unitValue.toDoubleOrNull();val a=factor(unitFrom);val b=factor(unitTo)
                                    unitOutput=if(v!=null&&a!=null&&b!=null&&group(unitFrom)==group(unitTo)) "%.7g %s".format(java.util.Locale.FRANCE,v*a/b,unitTo) else "Valeur ou unités incompatibles."
                                },colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Night)){Text("Convertir")}
                                if(unitOutput.isNotBlank()) Text(unitOutput,color=Color.White)
                            }
                        }
                    }
                }
                if(tab=="Accueil" || tab=="Physique") {
                    item { Heading("LABORATOIRE DE PHYSIQUE") }
                    item {
                        Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
                            Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                Text("Vitesse moyenne : v = d / t",color=Yellow,fontWeight=FontWeight.Bold)
                                Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                    OutlinedTextField(distance,{distance=it},Modifier.weight(1f),label={Text("Distance (m)")},singleLine=true)
                                    OutlinedTextField(duration,{duration=it},Modifier.weight(1f),label={Text("Durée (s)")},singleLine=true)
                                }
                                Button(onClick={
                                    val d=distance.toDoubleOrNull();val t=duration.toDoubleOrNull()
                                    calcOutput=if(d!=null&&t!=null&&t>0) "%.4g m/s  •  %.4g km/h".format(java.util.Locale.FRANCE,d/t,d/t*3.6) else ""
                                    calcError=if(calcOutput.isBlank()) "La durée doit être strictement positive." else ""
                                },colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Night)){Text("Calculer la vitesse")}
                                Text("Force : F = m × a",color=Yellow,fontWeight=FontWeight.Bold)
                                Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                    OutlinedTextField(mass,{mass=it},Modifier.weight(1f),label={Text("Masse (kg)")},singleLine=true)
                                    OutlinedTextField(accel,{accel=it},Modifier.weight(1f),label={Text("Accélération")},singleLine=true)
                                }
                                Text("Puissance électrique : P = U × I",color=Yellow,fontWeight=FontWeight.Bold)
                                Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                    OutlinedTextField(voltage,{voltage=it},Modifier.weight(1f),label={Text("Tension (V)")},singleLine=true)
                                    OutlinedTextField(current,{current=it},Modifier.weight(1f),label={Text("Intensité (A)")},singleLine=true)
                                }
                                Button(onClick={
                                    val m=mass.toDoubleOrNull();val a=accel.toDoubleOrNull();val u=voltage.toDoubleOrNull();val i=current.toDoubleOrNull()
                                    calcOutput=if(m!=null&&a!=null&&u!=null&&i!=null&&m>=0) "Force : %.4g N  •  Puissance : %.4g W".format(java.util.Locale.FRANCE,m*a,u*i) else ""
                                    calcError=if(calcOutput.isBlank()) "Vérifie les valeurs numériques saisies." else ""
                                },colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Night)){Text("Calculer F et P")}
                                if(calcOutput.isNotBlank()) Text(calcOutput,color=Color.White)
                                if(calcError.isNotBlank()) Text(calcError,color=Color(0xFFFF8A80))
                            }
                        }
                    }
                }
                if(tab=="Accueil" || tab=="Chimie") {
                    item { Heading("ATELIER DE CHIMIE") }
                    item {
                        Card(colors=CardDefaults.cardColors(containerColor=Panel)) {
                            Column(Modifier.padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                Text("Calcul de masse molaire",color=Yellow,fontWeight=FontWeight.Bold)
                                OutlinedTextField(chemFormula,{chemFormula=it},Modifier.fillMaxWidth(),label={Text("Formule brute (H2O, NaCl, Ca(OH)2)")},singleLine=true)
                                Button(onClick={molarOutput=MolarMass.calculate(chemFormula)},colors=ButtonDefaults.buttonColors(containerColor=Yellow,contentColor=Night)){Text("Calculer M")}
                                if(molarOutput.isNotBlank()) Text(molarOutput,color=Color.White,fontSize=18.sp)
                                Text("Éléments intégrés : H, C, N, O, Na, Mg, Al, Si, P, S, Cl, K, Ca, Fe, Cu, Zn, Ag, I, Ba.",color=Color.LightGray,fontSize=10.sp)
                            }
                        }
                    }
                }
                if(tab=="Accueil" || tab=="Formules" || tab=="Expériences" || tab=="Physique" || tab=="Chimie") {
                    item {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(if(tab=="Expériences") "EXPÉRIENCES & MÉTHODES" else "BIBLIOTHÈQUE SCIENTIFIQUE",color=Yellow,fontWeight=FontWeight.Bold,modifier=Modifier.weight(1f))
                            TextButton(onClick={editId=null;title="";formula="";explanation="";category="Mes fiches";kind=if(tab=="Expériences")"Expérience" else "Cours";editing=true}) { Icon(Icons.Default.Add,null);Text("Ajouter") }
                        }
                        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                            categories.forEach { c -> FilterChip(selected=categoryFilter==c,onClick={categoryFilter=c},label={Text(c)}) }
                        }
                        FilterChip(selected=favOnly,onClick={favOnly=!favOnly},label={Text("Favoris")},leadingIcon={Icon(Icons.Default.Star,null)})
                    }
                    val scoped=visible.filter { e ->
                        when(tab) {
                            "Expériences" -> e.kind=="Expérience" || e.kind=="Méthode"
                            "Physique" -> e.category!="Chimie"
                            "Chimie" -> e.category=="Chimie"
                            else -> true
                        }
                    }
                    items(scoped,key={it.id}) { e ->
                        Card(onClick={selected=e},colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(14.dp)) {
                            Row(Modifier.fillMaxWidth().padding(11.dp),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                    Text(e.title,color=Color.White,fontWeight=FontWeight.SemiBold)
                                    Text(e.formula,color=Yellow,fontSize=16.sp)
                                    Text(e.category+" • "+e.kind,color=Color.LightGray,fontSize=10.sp)
                                }
                                IconButton(onClick={onSave(entries.map{if(it.id==e.id)it.copy(favorite=!it.favorite)else it})}) {
                                    Icon(if(e.favorite)Icons.Default.Star else Icons.Default.StarBorder,null,tint=Yellow)
                                }
                                IconButton(onClick={editId=e.id;title=e.title;formula=e.formula;explanation=e.explanation;category=e.category;kind=e.kind;editing=true}) {
                                    Icon(Icons.Default.Edit,null,tint=Color.LightGray)
                                }
                            }
                        }
                    }
                    if(scoped.isEmpty()) item { Text("Aucun contenu ici. Essaie une autre recherche ou ajoute une fiche.",color=Color.LightGray) }
                }
                item { Text("Hors connexion • Sauvegarde locale • Respecte les consignes de sécurité en laboratoire.",color=Color.Gray,fontSize=10.sp) }
            }
        }
        if(editing) AlertDialog(onDismissRequest={editing=false},title={Text(if(editId==null)"Nouvelle fiche" else "Modifier la fiche")},
            text={Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(title,{title=it},label={Text("Titre")},singleLine=true)
                OutlinedTextField(formula,{formula=it},label={Text("Formule / protocole")})
                OutlinedTextField(explanation,{explanation=it},label={Text("Explication / étapes")})
                OutlinedTextField(category,{category=it},label={Text("Catégorie")},singleLine=true)
                Row(horizontalArrangement=Arrangement.spacedBy(3.dp)) { listOf("Cours","Formule","Expérience","Méthode").forEach { k -> FilterChip(selected=kind==k,onClick={kind=k},label={Text(k,fontSize=10.sp)}) } }
            }},
            confirmButton={TextButton(onClick={
                if(title.isNotBlank()&&formula.isNotBlank()) {
                    val e=Entry(editId?:System.currentTimeMillis(),title.trim(),category.trim().ifBlank{"Mes fiches"},formula.trim(),explanation.trim(),kind,entries.firstOrNull{it.id==editId}?.favorite?:false)
                    onSave(if(editId==null)entries+e else entries.map{if(it.id==editId)e else it})
                }
                editing=false
            }){Text("Enregistrer")}},
            dismissButton={Row {
                if(editId!=null)TextButton(onClick={onSave(entries.filterNot{it.id==editId});editing=false}){Text("Supprimer",color=Color.Red)}
                TextButton(onClick={editing=false}){Text("Annuler")}
            }})
    }
}

@Composable private fun Heading(s:String){Text(s,color=Yellow,fontWeight=FontWeight.Bold,fontSize=12.sp)}

@Composable private fun UnitButton(value:String,onPick:(String)->Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick={open=true}){Text(value)}
        DropdownMenu(expanded=open,onDismissRequest={open=false}) {
            listOf("km/h","m/s","km","m","cm","kg","g","L","mL").forEach { u -> DropdownMenuItem(text={Text(u)},onClick={onPick(u);open=false}) }
        }
    }
}
private fun group(u:String)=when(u){"km/h","m/s"->"speed";"km","m","cm"->"length";"kg","g"->"mass";"L","mL"->"volume";else->""}
private fun factor(u:String):Double?=when(u){"km/h"->1.0/3.6;"m/s"->1.0;"km"->1000.0;"m"->1.0;"cm"->0.01;"kg"->1.0;"g"->0.001;"L"->1.0;"mL"->0.001;else->null}

private class ExpressionParser(private val source:String) {
    private var p=0
    private fun skip(){while(p<source.length&&source[p].isWhitespace())p++}
    private fun eat(c:Char):Boolean{skip();if(p<source.length&&source[p]==c){p++;return true};return false}
    private fun expr():Double{var v=term();while(true){v=when{eat('+')->v+term();eat('-')->v-term();else->return v}}}
    private fun term():Double{var v=unary();while(true){v=when{eat('*')->v*unary();eat('/')->{val d=unary();if(d==0.0)error("Division par zéro");v/d};else->return v}}}
    private fun unary():Double{if(eat('+'))return unary();if(eat('-'))return -unary();val v=atom();return if(eat('^'))v.pow(unary())else v}
    private fun atom():Double{
        skip()
        if(eat('(')){val v=expr();if(!eat(')'))error("Parenthèse manquante");return v}
        if(p<source.length&&source[p].isLetter()){
            val st=p;while(p<source.length&&source[p].isLetter())p++;val n=source.substring(st,p).lowercase()
            if(n=="pi")return Math.PI
            if(n=="e")return Math.E
            if(!eat('('))error("Fonction inconnue : "+n)
            val x=expr();if(!eat(')'))error("Parenthèse manquante")
            return when(n){"sqrt"->{if(x<0)error("Racine négative");sqrt(x)};"sin"->sin(Math.toRadians(x));"cos"->cos(Math.toRadians(x));"tan"->tan(Math.toRadians(x));"ln"->{if(x<=0)error("ln exige une valeur positive");ln(x)};"log"->{if(x<=0)error("log exige une valeur positive");log10(x)};else->error("Fonction inconnue : "+n)}
        }
        val st=p;var dot=false
        while(p<source.length&&(source[p].isDigit()||(source[p]=='.'&&!dot))){if(source[p]=='.')dot=true;p++}
        if(st==p)error("Nombre attendu")
        return source.substring(st,p).toDouble()
    }
    fun run():Double{val v=expr();skip();if(p!=source.length)error("Symbole inattendu");if(!v.isFinite())error("Résultat non défini");return v}
}
private object Calc {
    fun evaluate(s:String):Pair<String,String> = try {
        val v=ExpressionParser(s.replace(',','.')).run()
        (if(abs(v)<1e15&&v%1.0==0.0)v.toLong().toString() else "%.10g".format(java.util.Locale.US,v)) to ""
    } catch(t:Throwable) { "" to (t.message?:"Expression invalide") }
}

private class FormulaParser(private val s:String) {
    private var p=0
    private val masses=mapOf("H" to 1.008,"C" to 12.011,"N" to 14.007,"O" to 15.999,"Na" to 22.990,"Mg" to 24.305,"Al" to 26.982,"Si" to 28.085,"P" to 30.974,"S" to 32.06,"Cl" to 35.45,"K" to 39.098,"Ca" to 40.078,"Fe" to 55.845,"Cu" to 63.546,"Zn" to 65.38,"Ag" to 107.868,"I" to 126.904,"Ba" to 137.327)
    private fun count():Int{val st=p;while(p<s.length&&s[p].isDigit())p++;return if(st==p)1 else s.substring(st,p).toInt().also{if(it<=0)error("Indice invalide")}}
    private fun group():Double{
        var sum=0.0
        while(p<s.length&&s[p]!=')') {
            if(s[p]=='('){p++;val inner=group();if(p>=s.length||s[p]!=')')error("Parenthèse manquante");p++;sum+=inner*count()}
            else {
                if(!s[p].isUpperCase())error("Formule invalide")
                val st=p;p++;if(p<s.length&&s[p].isLowerCase())p++
                val symbol=s.substring(st,p);sum+=(masses[symbol]?:error("Élément non pris en charge : "+symbol))*count()
            }
        }
        return sum
    }
    fun calculate():Double{if(s.isBlank()||s.length>120)error("Formule vide ou trop longue");val v=group();if(p!=s.length)error("Parenthèse fermante inattendue");if(v<=0||s.isBlank())error("Formule vide");return v}
}
private object MolarMass {
    fun calculate(input:String):String=try {
        val v=FormulaParser(input.replace(" ","")).calculate()
        "M = %.4f g/mol".format(java.util.Locale.FRANCE,v)
    } catch(t:Throwable) { "Formule invalide : "+(t.message?:"vérifie la saisie") }
}

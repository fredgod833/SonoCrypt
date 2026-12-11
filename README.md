# SonoCrypt

Codage phonétique du français, tolérant aux fautes d'orthographe, pour Java 8 et plus.
*French phonetic encoding, tolerant to spelling mistakes, for Java 8+ (English below).*

SonoCrypt donne à chaque mot un code qui ne dépend que de sa prononciation. Deux mots de même code se prononcent de
façon voisine : on retrouve ainsi un mot malgré une faute de saisie.

| Saisie | Code |
|---|---|
| `Échalote`, `echalote`, `échalotte` | `e6alot` |
| `gingembre`, `jingembre` | `j1j4br` |
| `rouge`, `rouje` | `r2j` |
| `nuggets`, `nuguets` | `nu9e` |

Fautes rattrapées : accents et cédilles oubliés ou erronés, majuscules, pluriels, consonnes doublées ou simplifiées,
consonnes muettes finales, h initial oublié, graphies phonétiques (`mèson` pour `maison`). SonoCrypt privilégie la
tolérance aux fautes : quelques petits mots de prononciation proche peuvent recevoir le même code.

## Utilisation

```xml
<dependency>
    <groupId>com.fgodard</groupId>
    <artifactId>sonocrypt</artifactId>
    <version>1.0.0</version>
</dependency>
```

```java
SonoCrypt sonoCrypt = new SonoCrypt();          // sans état, partageable entre threads
String code = sonoCrypt.encode("Échalote");     // "e6alot"
```

`encode` accepte `null` et toute chaîne : les caractères autres que des lettres sont ignorés, et le résultat n'est
jamais `null` (chaîne vide sans lettre). Pour une recherche sur plusieurs mots, encodez chaque mot séparément.

Le code n'est **jamais plus long que le mot** : aucune règle ne remplace un texte par un texte plus long (vérifié aussi
sur les 142 694 formes de Lexique 3.83). Une colonne de base de données de la longueur du mot suffit donc à enregistrer
son code. Seule exception : les ligatures typographiques (`ﬁ`, `ﬂ`), dont la majuscule s'écrit en deux lettres.

Les codes font partie du contrat : ils ne changent qu'avec une nouvelle version **majeure**, qui impose de
recalculer les codes déjà enregistrés.

## Comparaison avec les autres codages phonétiques du français

SonoCrypt a été mesuré face à Phonex, Sonnex, Phonétique, FONEM et Soundex2, sur un même banc :

- **3 000 mots courants** tirés de Lexique 3.83 (CC BY-SA 4.0), et **13 962 saisies fautives** construites à partir
  de ces mots, classées par type de faute ;
- **230 vraies fautes** relevées par les contributeurs de Wikipédia (CC BY-SA) ;
- **1 095 paires d'homophones** du banc (mots bien orthographiés de même prononciation).

Les codes des autres algorithmes sont ceux de leurs implémentations de référence dans la bibliothèque talisman 1.1.6.
Chaque mot est encodé tel quel, sans pré-traitement.

Une faute est **rattrapée** quand la saisie reçoit le code du mot visé, et celui d'aucun autre mot du banc de
prononciation différente : la recherche retrouve le bon mot, sans remonter de mot sans rapport.

Pour les **homophones**, le **F1** mesure si un codage donne le même code aux mots qui se prononcent pareil, et
seulement à eux. C'est la moyenne harmonique de deux taux, calculés sur les paires de mots du banc :

- le **rappel** : part des paires d'homophones qui reçoivent le même code ;
- la **précision** : part des paires de même code qui sont des homophones.

Le F1 n'est élevé que si les deux le sont. Les sons qu'un code n'a pas à distinguer sont confondus : é et è, o ouvert
et fermé, « eu » et e muet, « un » et « in ».

| Mesure | SonoCrypt | Phonétique | Sonnex | FONEM | Phonex | Soundex2 |
|---|---|---|---|---|---|---|
| Fautes d'orthographe rattrapées | **78,3 %** | 69,6 % | 63,8 % | 45,4 % | 33,2 % | 30,3 % |
| Vraies fautes (Wikipédia) rattrapées | **69,1 %** | 65,2 % | 47,0 % | 54,3 % | 23,9 % | 44,8 % |
| Fautes de frappe rattrapées | 6,0 % | 5,8 % | 3,7 % | 3,8 % | 5,0 % | **23,0 %** |
| Homophones : F1 | 77,9 % | 61,0 % | **88,0 %** | 20,4 % | 9,8 % | 18,2 % |

En résumé :

- SonoCrypt rattrape le plus de fautes d'orthographe, sur le banc construit comme sur les vraies fautes.
- Sonnex distingue mieux les homophones de mots bien orthographiés (F1 88,0 %), mais il ne gère pas les accents
  oubliés. Si l'on retire les accents avant tous les codages, Sonnex tombe à 70,9 % sur les homophones, et SonoCrypt
  reste premier sur les fautes d'orthographe (78,3 %, contre 69,9 % pour Phonétique et 63,1 % pour Sonnex).
- Phonex donne un peu moins de faux positifs (la saisie reçoit aussi le code d'un mot sans rapport) sur les fautes
  d'orthographe : 11,5 %, contre 12,4 % pour SonoCrypt. Il distingue les lettres accentuées, que SonoCrypt confond
  volontairement parce que les accents sont souvent oubliés. Il le paie en tolérance : il ne rattrape que 10,4 % des
  accents oubliés, et aucun accent ajouté ni aucune cédille oubliée. Si l'on retire les accents avant le codage, ses
  faux positifs montent à 14,8 %.
- Soundex2 rattrape le plus de fautes de frappe (lettre oubliée, lettres inversées : 23,0 %), car son code ne garde
  que la première lettre et quelques consonnes, sur 4 caractères au plus. Il le paie en faux positifs : près de deux
  saisies sur trois reçoivent aussi le code d'un mot sans rapport (63,6 % des fautes d'orthographe, 60,3 % des fautes
  de frappe). Les autres codages rattrapent moins de 7 % des fautes de frappe : elles demandent une autre technique,
  comme la distance d'édition.

Données du banc (CC BY-SA) et méthode de mesure disponibles sur demande. Les codes des autres algorithmes se
recalculent avec talisman 1.1.6.

## Licence

Required Notice: Copyright (C) 2026 Frédéric Godard

SonoCrypt est distribué sous la licence **PolyForm Noncommercial 1.0.0** (`PolyForm-Noncommercial-1.0.0`), dont le
texte est dans [LICENSE](LICENSE). Le code est lisible, mais SonoCrypt n'est pas un logiciel libre au sens de l'OSI :

- **usage non commercial libre** : usage personnel sans application commerciale prévue (étude, recherche, loisirs,
  projets amateurs), et usage par une association caritative, un établissement d'enseignement, un organisme de
  recherche publique, de sécurité publique, de santé ou de protection de l'environnement, ou une administration ;
- **tout usage commercial demande une licence commerciale**, disponible auprès de l'auteur : intégration dans un
  produit ou un service payant, usage par une entreprise pour son activité, y compris côté serveur et sans
  modification.

Ce résumé n'a pas de valeur juridique : seul le texte de la licence fait foi.

Toute copie redistribuée, même modifiée, doit être accompagnée du texte de la licence (ou de son adresse) et de la
ligne « Required Notice » ci-dessus.

## Contributions

Pour que la licence commerciale reste possible, toute contribution n'est acceptée qu'avec un accord écrit qui en cède
les droits à l'auteur (CLA). Ouvrez d'abord une issue pour en discuter.

---

## English

SonoCrypt gives each French word a code that depends only on its pronunciation, so a word can be found despite a
spelling mistake (missing accents, doubled or single consonants, plurals, silent final consonants, phonetic spellings).
Usage: `new SonoCrypt().encode("Échalote")` returns `"e6alot"`; the class is stateless and thread-safe, `encode` accepts
`null` and never returns `null`; the code is never longer than the word (except for typographic ligatures such as `ﬁ`).
Codes only change with a new major version.

Compared with Phonex, Sonnex, Phonétique, FONEM and Soundex2 (reference implementations from talisman 1.1.6) on 3,000
common words from Lexique 3.83 and 13,962 misspellings, SonoCrypt catches the most spelling mistakes (the misspelling
gets the code of the intended word, and of no unrelated word): 78.3 %, against 69.6 % for the next best (Phonétique). On
230 real mistakes collected by Wikipedia contributors: 69.1 %, against 65.2 %. Sonnex separates homophones of correctly
spelled words better (F1, the harmonic mean of recall and precision on pairs of homophones: 88.0 % against 77.9 %), but
does not handle missing accents. Phonex gives slightly fewer false positives on spelling mistakes (11.5 % against 12.4
%) because it keeps accented letters apart, at the cost of missing 89.6 % of forgotten accents. Soundex2 catches the
most typing errors (missing or swapped letters: 23.0 %), as its code keeps only the first letter and a few consonants,
but nearly two inputs out of three also get the code of an unrelated word; for typing errors, use an edit distance.
Details in the French section above. Benchmark data (CC BY-SA) and measurement method available on request; the codes of
the other algorithms can be recomputed with talisman 1.1.6.

License: **PolyForm Noncommercial 1.0.0** (`PolyForm-Noncommercial-1.0.0`, see [LICENSE](LICENSE)). Source available,
not OSI open source: free for any noncommercial purpose (personal use, charities, education, public research,
government institutions); any commercial use, including server-side use without modification, requires a commercial
license from the author. Redistributed copies must include the license terms and the `Required Notice` line.
Contributions require a contributor license agreement (CLA).

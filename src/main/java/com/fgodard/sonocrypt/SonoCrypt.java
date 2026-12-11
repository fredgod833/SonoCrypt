/*
 * SonoCrypt : codage phonétique du français, tolérant aux fautes d'orthographe.
 * Required Notice: Copyright (C) 2026 Frédéric Godard
 *
 * Licensed under the PolyForm Noncommercial License 1.0.0: use for any noncommercial purpose only. The terms are in
 * the LICENSE file and at <https://polyformproject.org/licenses/noncommercial/1.0.0>. A commercial license is
 * available from the author.
 *
 * SPDX-License-Identifier: PolyForm-Noncommercial-1.0.0
 */
package com.fgodard.sonocrypt;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Encodeur phonétique SonoCrypt pour le français, conçu par Frédéric Godard : il donne à chaque mot un code qui ne
 * dépend que de sa prononciation, pour retrouver un mot malgré une faute de saisie (accent oublié, consonne doublée
 * ou simplifiée, consonne muette oubliée ou mal choisie, graphie phonétique). La tolérance aux fautes prime : quelques
 * mots de prononciation voisine peuvent recevoir le même code.
 *
 * <p>Le calcul se fait en trois temps :</p>
 * <ol>
 *   <li>normalisation : passage en majuscules ; lettres accentuées, cédilles et ligatures (œ, æ) ramenées à leur
 *   lettre de base ; tout autre caractère retiré (chiffres, espaces, tirets, apostrophes, lettres absentes de la
 *   liste des accents) ;</li>
 *   <li>règles principales, appliquées au mot dans leur ordre de déclaration : chacune lit des majuscules (lettres pas
 *   encore traitées) et écrit des minuscules ou des chiffres (sons déjà codés), que les règles suivantes ne
 *   retraitent pas, mais qu'elles peuvent regarder, par exemple pour savoir si une voyelle suit ;</li>
 *   <li>passage en minuscules, puis règles finales : lettres répétées réduites à une seule, et une seule graphie pour
 *   chaque son.</li>
 * </ol>
 *
 * <p>Principaux symboles du code :</p>
 * <ul>
 *   <li>{@code 1} : son « in » (in, im, ain, ein, un, en final, ens final après e ou y) ;</li>
 *   <li>{@code 2} : son « ou » (ou, oo, w devant une voyelle) ;</li>
 *   <li>{@code 3} : son « on » (on, om) ;</li>
 *   <li>{@code 4} : son « an » (an, am, en, em) ;</li>
 *   <li>{@code 5} : son « oi » (oi, oy final, oua, wa) ;</li>
 *   <li>{@code 6} : son « ch » (ch, sh) ;</li>
 *   <li>{@code 8} : « ing » final des mots anglais ({@code parking}) ;</li>
 *   <li>{@code 9} : g de « gg » ou « gu » devant e, i, y, et « gu » final, dur ou doux selon l'origine du mot
 *   ({@code nuggets}, {@code figue}, {@code guerre}) ;</li>
 *   <li>{@code y} : yod (gn, eil, aill, ail final, euil, ouil, ien ; {@code y} devant une consonne devient {@code i}) ;
 *   « ill » seul reste {@code il} ({@code fille} et {@code fil} se confondent) ;</li>
 *   <li>{@code e} : é, è, ê, ë, ai, ei, eu, œu, er, ez et ay finals ;</li>
 *   <li>{@code o} : o, au, eau ;</li>
 *   <li>{@code c} ou {@code k} : son [k] (c dur, k, q, qu), écrit {@code c} devant a, o, u et les sons 1 à 5,
 *   {@code k} ailleurs ;</li>
 *   <li>{@code s} : s, z, c doux ; {@code j} : j, g doux ; {@code f} : f, ph ; {@code x} : x, ks.</li>
 * </ul>
 *
 * <p>Lettres muettes retirées : h ; s final ; une lettre finale d, e, p ou t ; x final après au, eau, eu, ou, oi ;
 * g final après un son nasal ; « ent » final après ai, oi, ui ({@code étaient} et {@code était} se confondent).</p>
 *
 * <p>Les codes font partie du contrat : toute modification d'une règle qui change un code impose une nouvelle version
 * majeure, car les codes déjà enregistrés par les applications seraient à recalculer.</p>
 *
 * <p>Exemple : {@code new SonoCrypt().encode("Échalotte")} et {@code new SonoCrypt().encode("echalote")} donnent
 * tous deux {@code e6alot}.</p>
 *
 * <p>Thread-safe : la classe est sans état et tous ses patrons sont compilés une seule fois ; une même instance
 * peut être partagée par tous les threads.</p>
 */
public final class SonoCrypt {

    /**
     * Lettres accentuées, cédilles et ligatures reconnues, en majuscules : celles du français, et les autres lettres
     * de l'alphabet latin occidental (Latin-1) qu'on rencontre dans les noms d'origine étrangère (á, å, í, ó, ø, ú, ý).
     * Leur lettre de base est dans {@link #ACCENTS_TO}, à la même position. Une lettre absente des deux listes est
     * retirée du mot.
     */
    private static final String ACCENTS_FROM = "ÀÂÄÃÁÅÉÈÊËŒÆÌÎÏÍÒÔÖÕÓØÙÛÜÚÝŸÑÇ";

    /** Lettre de base de chaque caractère de {@link #ACCENTS_FROM}, à la même position (œ et æ donnent e). */
    private static final String ACCENTS_TO = "AAAAAAEEEEEEIIIIOOOOOOUUUUYYNC";

    /** Tout caractère autre qu'une lettre de base majuscule, retiré du mot après la normalisation. */
    private static final Pattern NON_LETTERS = Pattern.compile("[^A-Z]");

    /** Une règle de substitution : patron, remplacement, et si elle s'applique à toutes les occurrences. */
    private static final class Rule {

        /** Patron recherché. */
        private final Pattern pattern;

        /** Remplacement, avec les références de groupe {@code $1} de {@link java.util.regex.Matcher}. */
        private final String replacement;

        /** Vrai pour remplacer toutes les occurrences, faux pour la première seulement. */
        private final boolean global;

        /** Crée une règle immuable (pas de {@code record} : la bibliothèque vise Java 8). */
        private Rule(Pattern pattern, String replacement, boolean global) {
            this.pattern = pattern;
            this.replacement = replacement;
            this.global = global;
        }

        /** Applique la règle à un code en cours de calcul. */
        private String apply(String code) {
            return global
                    ? pattern.matcher(code).replaceAll(replacement)
                    : pattern.matcher(code).replaceFirst(replacement);
        }
    }

    /** Règle appliquée à toutes les occurrences du patron. */
    private static Rule all(String regex, String replacement) {
        return new Rule(Pattern.compile(regex), replacement, true);
    }

    /**
     * Règle appliquée à la première occurrence du patron seulement, pour les règles ancrées en début ou en fin de
     * mot.
     */
    private static Rule once(String regex, String replacement) {
        return new Rule(Pattern.compile(regex), replacement, false);
    }

    /**
     * Voyelle, à l'écrit (majuscule, pas encore traitée) ou déjà codée (minuscule, ou chiffre d'un son nasal ou
     * composé) : une consonne qui la précède se prononce, et ne forme pas de son nasal avec la voyelle d'avant.
     */
    private static final String VOWEL_LIST = "123458AEIOUYaeiouy";

    /** Classe d'expression régulière d'une voyelle, écrite ou déjà codée (voir {@link #VOWEL_LIST}). */
    private static final String VOWEL = "[" + VOWEL_LIST + "]";

    /**
     * Classe d'expression régulière de tout caractère qui n'est pas une voyelle au sens de {@link #VOWEL_LIST} :
     * consonne, écrite ou déjà codée ({@code 6}, {@code 9}).
     */
    private static final String CONSONANT = "[^" + VOWEL_LIST + "]";

    /** Règles phonétiques principales, appliquées dans cet ordre. */
    private static final List<Rule> MAIN_RULES = Collections.unmodifiableList(Arrays.asList(
        all("PH", "f"),
        all("QU?", "k"),
        once("^DESH", "DES"),
        all("[CS]H", "6"),
        all("C(?=[EIY])", "s"),
        all("C(?=" + VOWEL + ")", "c"),
        all("C", "k"),
        // suggestion, suggérer : seule famille française en « gge », prononcée « gj » ; aussi un seul g (sugestion)
        all("SUG[G]*E", "SUJE"),
        all("[G]*GN", "ny"),
        all("(BOUR|LON)[G]+$", "$1"),
        all("(BOUR|LON)[G]+(?=" + CONSONANT + ")", "$1"),
        once("(?<=" + CONSONANT + ")ING(S)?$", "8$1"),
        all("GU(?=[AO])", "g"),
        all("G(?:G+U?|U)(?=[EIYei])", "9"),
        once("GU(S)?$", "9$1"),
        all("G(?=[EIYei])", "j"),
        all("[G]+[U]+(?=" + VOWEL + ")", "g"),
        all("[G]+", "g"),
        all("[AE]IN[N]?(?=" + VOWEL + ")", "en"),
        all("[AE]IN", "1"), // « ain », « ein »
        all("OIN[N]?(?=" + VOWEL + ")", "5n"),
        all("OIN", "21"),
        // « aient », « oient », « uient » : terminaison verbale muette (étaient, voient, fuient)
        once("(?<=[AOU]I)ENT$", ""),
        all("IEN[N]?(?=" + VOWEL + ")", "yen"),
        all("IEN", "y1"),
        once("FEMME(S)?$", "fam$1"), // « femme » prononcé « fam » (et non « âme »)
        once("EMMENT$", "am4"),
        once("EMME(S)?$", "em$1"),
        once("ENNE(S)?$", "en$1"),
        once("(?<=[EY])ENS?$|EN$", "1"),
        all("E([MN])(?=" + VOWEL + ")", "e$1"),
        all("E[MN]", "4"),
        all("EUR[R]?", "er"),
        all("EIL(L)?", "ey"), // « eil » toujours prononcé avec un yod, même sans le e final (groseile, groseill)
        all("AILL", "ay"), // « aill » partout (volaill), mais pas « aile »
        once("AIL(S)?$", "ay$1"),
        all("EUIL(L)?", "ey"),
        all("OUIL(L)?", "2y"),
        all("ILL", "il"),
        all("[E]?AU", "o"),
        all("O[OU]", "2"),
        all("[O]?EU", "e"),
        all("UN[N]?(?=" + VOWEL + ")", "un"),
        all("UN", "1"),
        once("^MONSI", "mesi"),
        all("O([MN])\\1?(?=" + VOWEL + ")", "o$1"),
        all("OMNE", "one"),
        all("OMN", "omn"),
        all("O[MN]", "3"),
        all("A([MN])\\1?(?=" + VOWEL + ")", "a$1"),
        once("AN(S)?$", "4$1"),
        all("AN(?=" + CONSONANT + ")", "4"),
        all("AM([BPFf])", "4$1"),
        all("[AE]I", "e"),
        all("OI|OY(S)?$", "5$1"),
        all("OY", "5y"),
        once("S$", ""),
        once("(?:E[RZ]|AY)$", "e"),
        all("AY", "ei"),
        all("[IY]([MN])\\1?(?=" + VOWEL + ")", "i$1"),
        all("[IY]([MN])\\1?(?=[69BCDFGJKLPQRSTVWXZcdfsgjk])", "1"),
        all("[IY][MN]$", "1"),
        all("[IY]", "i"),
        all("H", ""),
        once("(?<=[1234])g$", ""),
        once("([oe25])X$", "$1"),
        once("[DEPT]$", "")
    ));

    /** Règles phonétiques finales, appliquées dans cet ordre. */
    private static final List<Rule> FINAL_RULES = Collections.unmodifiableList(Arrays.asList(
        all("(.)\\1{1,}", "$1"),
        all("kc", "c"), // « cc » devant a, o, u ou une consonne : un seul son k (broccoli, accord)
        all("k(?=[12345aou])", "c"),
        all("y(?=[^12345aeiouy])", "i"),
        all("z", "s"),
        all("w(?=[134aeiouy])", "2"),
        all("w2", "2"),
        all("[2w]a", "5"),
        all("ks", "x")
    ));

    /**
     * Calcule le code phonétique d'un mot : majuscules, accents, cédilles et ligatures sont d'abord ramenés à la
     * lettre de base, et tout caractère autre qu'une lettre est ignoré ; les règles phonétiques s'appliquent
     * ensuite dans leur ordre de déclaration.
     *
     * @param word mot à encoder, en majuscules ou minuscules, avec ou sans accents ; peut contenir d'autres
     *     caractères (chiffres, tirets, apostrophes), qui sont ignorés ; {@code null} accepté
     * @return code phonétique en minuscules, chiffres pour les sons composés, jamais {@code null} ; chaîne vide si
     *     le mot est {@code null} ou ne contient aucune lettre
     */
    public String encode(String word) {
        if (word == null) {
            return "";
        }
        String upper = word.toUpperCase(Locale.ROOT);
        StringBuilder withoutAccents = new StringBuilder(upper.length());
        for (int i = 0; i < upper.length(); i++) {
            char c = upper.charAt(i);
            int accent = ACCENTS_FROM.indexOf(c);
            withoutAccents.append(accent >= 0 ? ACCENTS_TO.charAt(accent) : c);
        }

        String code = NON_LETTERS.matcher(withoutAccents).replaceAll("");

        for (Rule rule : MAIN_RULES) {
            code = rule.apply(code);
        }

        code = code.toLowerCase(Locale.ROOT);

        for (Rule rule : FINAL_RULES) {
            code = rule.apply(code);
        }

        return code;
    }

}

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
/**
 * SonoCrypt, codage phonétique du français tolérant aux fautes d'orthographe : la classe
 * {@link com.fgodard.sonocrypt.SonoCrypt} donne à chaque mot un code qui ne dépend que de sa prononciation,
 * pour retrouver un mot malgré une faute (accent oublié, consonne doublée ou simplifiée, pluriel, graphie
 * phonétique). Bibliothèque sans dépendance ni état, utilisable depuis n'importe quelle application Java 8 ou plus.
 */
package com.fgodard.sonocrypt;

#!/usr/bin/env python3
"""Derives the grammatical gender of every item and block name from a small dictionary of head nouns.

  python build.py <dir with Minecraft lang files> <output dir>

German compounds take the gender of their last part ("Diamantspitzhacke" -> "Spitzhacke" -> f), so heads-de_de.json
maps word endings; the longest matching ending wins. In French, Spanish and Italian the first word is the head
("Bûche de chêne" -> "bûche" -> f); "skip" marks leading adjectives such as "grande".

overrides-<lang>.json fixes single keys. Codes: m, f, n, p (plural), mp, fp (plural with gender), none (no article,
e.g. Spanish spawn eggs "Generar aldeano").

Writes <output dir>/<lang>.json and prints the names it could not resolve; those get no article in the game.
"""
import json
import os
import re
import sys

LANGUAGES = ['de_de', 'fr_fr', 'es_es', 'it_it']
NAME_KEY = re.compile(r'(item|block)\.minecraft\.[a-z0-9_]+')
# words after which the head of a German name has ended: "Herz des Meeres", "Buch und Feder"
DE_BREAKS = {'des', 'der', 'und', 'mit', 'aus', 'von', 'vom', 'im', 'am', 'zum', 'zur', 'auf'}
HERE = os.path.dirname(os.path.abspath(__file__))


def load(path):
    if not os.path.exists(path):
        return {}
    with open(path, encoding='utf-8') as f:
        return json.load(f)


def german_head(name):
    words = name.split()
    for index, word in enumerate(words):
        if index > 0 and word in DE_BREAKS:
            words = words[:index]
            break
    return re.split(r'-', words[-1])[-1].lower()


def german_gender(name, heads):
    head = german_head(name)
    for length in range(len(head), 1, -1):
        code = heads.get(head[-length:])
        if code:
            return code
    return None


def romance_gender(name, heads):
    for word in re.split(r"[\s']+", name.lower()):
        code = heads.get(word)
        if code != 'skip':
            return code
    return None


def main():
    lang_dir, out_dir = sys.argv[1], sys.argv[2]
    os.makedirs(out_dir, exist_ok=True)
    english = load(os.path.join(lang_dir, 'en_us.json'))
    keys = [k for k in english if NAME_KEY.fullmatch(k)]
    for language in LANGUAGES:
        names = load(os.path.join(lang_dir, language + '.json'))
        heads = load(os.path.join(HERE, f'heads-{language}.json'))
        overrides = load(os.path.join(HERE, f'overrides-{language}.json'))
        genders, unknown = {}, []
        for key in keys:
            name = names.get(key)
            if name is None or '%' in name:
                continue
            code = overrides.get(key) or (german_gender(name, heads) if language == 'de_de' else romance_gender(name, heads))
            if code and code != 'none':
                genders[key] = code
            elif not code:
                unknown.append(f'{key} = {name}')
        with open(os.path.join(out_dir, language + '.json'), 'w', encoding='utf-8') as f:
            json.dump(dict(sorted(genders.items())), f, ensure_ascii=False, indent=1)
            f.write('\n')
        print(f'{language}: {len(genders)} with gender, {len(unknown)} unknown')
        for line in unknown:
            print('   ', line)


if __name__ == '__main__':
    main()

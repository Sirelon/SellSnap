# Decisions API for the attribute fill

Can OpenAI's Decisions API (`POST /v1/decisions`, `gpt-6-luna`) replace the attribute-fill turn
(`OpenAIClient.fillAdditionalInfo`)? Bench run 2026-11-29 on 35 clothing listings.

Sources: [Decisions guide](https://developers.openai.com/api/docs/guides/decisions),
[create reference](https://developers.openai.com/api/reference/resources/decisions/methods/create),
[pricing](https://developers.openai.com/api/docs/pricing). Decisions: input $0.10 / 1M tokens,
output not charged, 1-400 questions per request, 2-255 choices per `choice` question, images
as data URLs or public URLs, no `previous_response_id`.

## Setup

- Items: the 35 clothing and footwear attempts in Firestore `ad_generations` that sellers
  published (31 PL, 4 UA, mostly shoes). Every OLX advert had ended (410), so the published
  attributes were not available; disagreements were judged by eye from the photos.
- Per item: a fresh listing turn exactly like `analyzeThing` (gpt-6.1-terra, effort `none`,
  1280 px / JPEG 75, `detail: high`, stored), then three attribute fills on that listing:
  - **A (production):** the fill turn chained with `previous_response_id`, production prompt.
  - **B (Decisions):** one `choice` question per single-select attribute, OLX option labels as
    values plus an `unknown` choice; input = the listing title and description, the seller note
    and the same photos.
  - **B-text:** B without the photos.
- Category: OLX `categories/suggestion` on the title, as in production. Every select attribute
  of these 17 categories has at most 253 options, so the brand list fits one question.
- Decisions answers only single-select attributes. PL multi-select `delivery` and text `bdo` were
  left empty by A on every item too.
- Script and raw answers: `.context/decisions-bench/` in the semarang workspace (not committed;
  the photos are seller pictures).

## Results

| | A production fill | B Decisions | B-text |
| --- | --- | --- | --- |
| Median time of the fill step | 3.1 s (p90 3.4) | 1.0 s (p90 1.8) | 0.5 s |
| Median cost of the fill step | $0.0097 | $0.0006 | $0.0003 |
| Select fields filled (of 175) | 103 | 124 | 83 |
| Required `state` filled (of 35) | 8 | 25 | 3 |

A and B gave the same answer on 142 of 175 fields. The 33 differences, judged from the photos:

- **Condition (`state`, required by OLX):** B filled 17 that A left empty. 14 right (new in box or
  with tags), 1 wrong (Pier One clogs with a tag, called used at 0.58), 2 not decidable.
- **Material:** B filled 7 that A left empty, all right (suede, Croslite on three Crocs, knit).
  A filled 3 that B left empty, all right (leather, suede, nubuck).
- **Size:** one wrong value each. A gave 38 for sandals the seller sold as 36, with no size in the
  photos; B gave 41 for shoes sold as 36, at confidence 0.12. Moon Boot 42/44: A `Pozostałe`,
  B 42 at 0.3; both acceptable.
- Colour, brand, season: the remaining differences are judgement calls (multicolour vs blue on a
  printed sneaker), not errors.

Without photos (B-text) condition and material stay empty: the photos carry them.

Confidence: B's one wrong size came at 0.12. A cut at 0.5 would drop it, and would also drop
three right answers (a condition at 0.2 and at 0.43, a material at 0.35).

## Findings outside Decisions

- The chained fill turn costs more than the listing turn: about $0.0097 against $0.0055,
  because the whole thread (photos included) is billed again with no cache hit (9,073 input
  tokens median, `cached_tokens` 0). Inferred: the instructions differ between the two turns,
  so the cached prefix does not match.
- Production leaves the required `state` empty on 27 of 35 items; the seller must pick it.

## Outside clothing (second run)

Run 2026-11-29 on 10 items outside clothing, same arms: 5 UA published adverts (TV, laptop,
games console, vacuum cleaner, desk lamp) and 5 PT generation attempts (steam cleaner, kitchen
robot, smartwatch, phone chargers, kids' lunch bag). PT had no published adverts. Cost $0.12.
Script and answers: `.context/decisions-bench2/` in the semarang workspace.

| | A production fill | B Decisions | B-text |
| --- | --- | --- | --- |
| Median time of the fill step | 2.5 s | 1.0 s | 0.6 s |
| Median cost of the fill step | $0.0062 | $0.0005 | $0.0001 |
| Select fields filled (of 37) | 20 | 22 | 16 |

A and B gave the same answer on 35 of 37 fields; neither made an error. B filled two that A left
empty: desk lamp use "for office" (0.92, plausible) and steam cleaner type "vacuum cleaner"
(0.49, the nearest of the offered types). Condition was filled equally (the items are used and
look used); the gain on condition is a clothing effect.

Non-select attributes are rare outside clothing: 10 of 124 fields across the 54 candidate items
(5 numeric, 4 text in a car-parts category the solar panel was routed to, 1 multi-select). A
filled the lamp's multi-select `peculiarities` and numeric `bulb_number`; Decisions cannot.
The largest option list in the 47 categories was 77 (`hoover_manufacturers`).

## Conclusion

On both sets Decisions fills as many or more fields, is as accurate, answers in a third of the
time and costs about 1/15 of the production fill step. Generation per listing drops from about
$0.015 to $0.006. Decisions answers single-select attributes only; text, numeric and
multi-select attributes are left for the seller, since the old fill left them empty on all
clothing and filled 2 of 124 elsewhere (SIR-215).

Total bench cost: $0.57 for clothing (listing $0.19, A $0.34, B $0.02, B-text $0.01) and $0.12 for
the second run.

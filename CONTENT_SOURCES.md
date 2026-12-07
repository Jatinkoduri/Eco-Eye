# Curated plant content and image credits

Reviewed 2026-12-03. These sources support the app's concise summaries; they are not a substitute for a verified identification or professional medical or veterinary advice. A provider match or reference photo does not confirm a species.

## Content

- **Climbing nightshade — *Solanum dulcamara*:** [NC State Extension: bittersweet nightshade](https://plants.ces.ncsu.edu/plants/solanum-dulcamara/) describes its wetland and disturbed habitat, purple flowers, red berries, attraction to bumblebees, human toxicity and possible skin irritation. Reviewed 2026-12-06. General statements about pets are not mapped to dogs, cats, or rabbits; each remains unknown. [GBIF species match](https://api.gbif.org/v1/species/2932737) identifies the exact species key. The app includes no third-party photo for this entry.

- **Perenual enrichment:** The [Perenual plant data API](https://perenual.com/docs/api) supplies optional English descriptions and botanical fields only after an exact species name is verified in both search and details responses. Common names, plant images, toxicity flags, and habitat are not inferred or used as safety guidance. The app links to the matching Perenual record. On 2026-12-06, the configured key returned one exact *Solanum dulcamara* search match, but the details endpoint returned HTTP 429; free-plan detail coverage could not be confirmed.

### Pet-specific coverage (reviewed 2026-12-06)

The table records each animal independently. Unknown means no sufficiently specific evidence was incorporated, not that the plant is safe. The summaries are educational and identification is uncertain. The source titles and review dates are displayed with supported cautions. All translations are machine-assisted and have not been reviewed by fluent speakers or veterinary specialists.

| Plant | Dog | Cat | Rabbit |
| --- | --- | --- | --- |
| Virginia creeper (*Parthenocissus quinquefolia*) | Unknown | Unknown | Unknown |
| Eastern poison ivy (*Toxicodendron radicans*) | Contact caution | Contact caution | Unknown |
| Boxelder (*Acer negundo*) | Unknown | Unknown | Unknown |
| Lily of the valley (*Convallaria majalis*) | Toxic if ingested | Toxic if ingested | Unknown |

- [ASPCA poison ivy](https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/poison-ivy) lists *Toxicodendron* as non-toxic to dogs and cats and states that pets can carry oil on their coats and expose people. The app presents this as a human contact concern, not poisoning in the pet. This genus-level entry covers *T. radicans*; no claim is made for rabbits.
- [ASPCA lily of the valley](https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/lily-valley) identifies *C. majalis* as toxic to dogs and cats. [RSPCA rabbit poisoning](https://science.rspca.org.uk/en/web/rspca/adviceandwelfare/pets/rabbits/health/poisoning) mentions rabbit poisoning involving lily of the valley but does not give a scientific name or route; it is insufficient for this specific rabbit entry.
- [Pet Poison Helpline Virginia creeper](https://www.petpoisonhelpline.com/poison/virginia-creeper/) names *P. quinquefolia* and discusses companion animals generally but its body does not identify the affected pet species. A [rabbit feeding list](https://www.medirabbit.com/EN/GI_diseases/Food/Toxic_plants_en.pdf) includes that botanical name but was not incorporated as species-specific veterinary evidence. The three entries remain unknown pending further review.
- [Cornell Veterinary Medicine on boxelder](https://www.vet.cornell.edu/about-us/news/20191205/seasonal-pasture-myopathy-adult-miniature-horse-mare) concerns horses; this is not evidence of dog, cat or rabbit effects. All three are unknown.
- Searches and reviewed references do not establish the absence of risk, nor guarantee exhaustive coverage. Consult a veterinarian or animal poison-control service for an exposure.

- **Virginia creeper — Parthenocissus quinquefolia:** [NC State Extension plant profile](https://plants.ces.ncsu.edu/plants/parthenocissus-quinquefolia/) for taxonomy, habitat, identifying features, adhesive disks and fruit hazard; [Poison Control: Virginia creeper](https://www.poison.org/articles/virginia-creeper-and-wisteria-toxicity-192) for human exposure and handling. Pet-specific effects are not asserted.
- **Eastern poison ivy — Toxicodendron radicans:** [NC State Extension profile](https://plants.ces.ncsu.edu/plants/toxicodendron-radicans/common-name/eastern-poison-ivy/) for habitat, growth forms, identification and the former name Rhus radicans; [CDC/NIOSH poisonous plants](https://www.cdc.gov/niosh/outdoor-workers/about/poisonous-plants.html) for urushiol, indirect exposure and precautions; [ASPCA poison ivy](https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/poison-ivy) for oil on pet coats.
- **Boxelder — Acer negundo:** [NC State Extension profile](https://plants.ces.ncsu.edu/plants/acer-negundo/common-name/boxelder/) for taxonomy, moist habitats, leaflets, paired fruits and the former name Negundo aceroides; [Cornell Veterinary Medicine](https://www.vet.cornell.edu/about-us/news/20191205/seasonal-pasture-myopathy-adult-miniature-horse-mare) and [University of Minnesota Extension](https://extension.umn.edu/agriculture/animals-and-livestock/horse/seasonal-pasture-myopathy) for equine poisoning from seeds. Human, dog and cat safety are not inferred from equine data.
- **Lily of the valley — Convallaria majalis:** [NC State Extension profile](https://plants.ces.ncsu.edu/plants/convallaria-majalis/common-name/lily-of-the-valley/) for taxonomy, habitat, morphology, rhizomes and human poisoning; [ASPCA lily of the valley](https://www.aspca.org/pet-care/aspca-poison-control/toxic-and-non-toxic-plants/lily-valley) for dogs, cats and horses. The distinct Appalachian species *Convallaria pseudomajalis* is not mapped to this entry.

## Matching

The app uses exact, normalized scientific names and the explicitly reviewed names *Rhus radicans* and *Negundo aceroides*. It accepts GBIF Backbone keys for the five species and the reviewed synonym keys (3039194, 3190628/6427274, 3189866/6359242, 7459480, and 2932737 respectively). The synonym keys resolve to subspecies within their respective species; see the [GBIF species API](https://api.gbif.org/v1/species/6427274) and [GBIF species API](https://api.gbif.org/v1/species/6359242). Numeric identifiers that are unknown or conflict with the provided name are not matched. No common-name-only or fuzzy matching is used. Pl@ntNet's GBIF identifier is not an independent verification of the plant pictured.

## Bundled reference photographs

The app labels these as reference images, not confirmation. Images were resized/re-encoded for display; credit and license links are also shown in the app. All were reviewed 2026-12-03:

| Species | Author | Source | License |
| --- | --- | --- | --- |
| Virginia creeper | AnRo0002 | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:20150513Parthenocissus_quinquefolia1.jpg) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) |
| Poison ivy | Broly0 | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Toxicodendron_radicans_Foliage.JPG) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) |
| Boxelder | AnRo0002 | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:20160826Acer_negundo1.jpg) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) |
| Lily of the valley | Tobias Schönberg | [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Convallaria_majalis_195895356.jpg) | [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/) |

# Preserve vacancies in planting groups

Removing or detaching a Planting from a row or grid leaves its layout position vacant rather than automatically reflowing or regenerating the other members. Layout capacity and active member count are therefore distinct; filling gaps is an explicit reset. This preserves the gardener's deliberate arrangement at the cost of retaining vacant positions in the Group's saved layout. See [US-APP-40](https://github.com/wetwicky/gardeno/issues/81).

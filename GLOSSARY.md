# Gardeno

Gardeno helps Québec gardeners plan planting dates and the layout of their growing spaces.

## Crops and calendar

**Crop**:
A kind of plant a gardener can choose from Gardeno's catalog.
_Avoid_: Planting (when referring to the kind rather than a particular placement)

**Crop catalog**:
The collection of **Crop**s and their supported planting information.

**Garden**:
The gardener's selected **Crop**s and chosen **Frost date**s for the **Garden calendar**.
_Avoid_: Garden Map (when referring to calendar choices)

**Planting method**:
A way of starting or planting a **Crop**, such as direct sowing or starting indoors for transplanting.

**Direct sowing**:
Sowing seeds where the **Crop** is intended to grow, rather than starting them indoors for transplanting.

**Indoor start**:
Starting a **Crop** indoors before moving it to its growing location.

**Transplant**:
Moving a young plant to its growing location after an **Indoor start**.

**Perennial**:
A plant that can live and grow for more than one **Season**.

**Planting window**:
A date or range of dates for a planting action on a **Crop** in a **Season**.

**Garden calendar**:
The gardener's timeline of **Planting window**s for selected **Crop**s and **Frost date**s.
_Avoid_: Garden Map

**Season**:
The calendar year for which **Planting window**s are calculated.

**Next-season preview**:
A temporary view of the **Garden calendar** for the year after the current **Season**.

**Succession sowing**:
Sowing the same **Crop** at intervals to extend the harvest.

## Frost dates

**Frost date**:
A last spring or first fall frost date used to anchor the **Garden calendar**.

**Last spring frost**:
The final frost of spring, used as an anchor for many **Planting window**s.

**First fall frost**:
The first frost of fall, used as an anchor for some **Planting window**s.

**Frost-date suggestion**:
A suggested pair of **Frost date**s for a location, based on a **Frost station** or a **Frost grid**.

**Frost station**:
A weather station with frost-date statistics used to suggest **Frost date**s.

**Frost grid**:
A geographic grid of estimated **Frost date**s, with each cell representing an area rather than a single station.

**Manual frost date**:
A **Frost date** entered by the gardener instead of accepted from a **Frost-date suggestion**.

**Frost-date provenance**:
The source and statistical context of a suggested **Frost date**, including its period and statistic.

**Climate normal**:
A climate statistic calculated for a designated standard period; Gardeno identifies the 1991–2020 mean as a normal.

## Frost-date comparison

**Frost-date error**:
The number of calendar days between a suggested frost date and the corresponding observed frost date.
_Avoid_: margin (when referring to measured prediction error)

**Frost-date mean absolute error (MAE)**:
The average absolute frost-date error across observations for one frost type.
_Avoid_: error margin

**Independent reference observation**:
An observed frost date whose record is documented as not having contributed to the gridded estimate being evaluated.
_Avoid_: independent observation (unless independence is established)

## Garden planning

**Garden Map**:
A named, scaled plan of one growing space, independent of the **Garden calendar**.

**Growing Area**:
The closed, straight-sided boundary of the growing space in a **Garden Map**.

**Bed**:
A separately named growing space contained within a **Growing Area**.

**Planting**:
An individual placement of a **Crop** in a **Bed**, with a location and a **Physical footprint**.
_Avoid_: Crop (when referring to a particular placement)

**Physical footprint**:
The area occupied by a **Planting**'s specified mature canopy in the plan.
_Avoid_: spacing guidance (when referring to physical size)

**Planting guidance**:
Optional, gardener-supplied advisory spacing and its context for a **Planting**.
_Avoid_: physical footprint, crop compatibility

**In-row spacing**:
The distance between positions along a row, used in a **Planting Group** layout or supplied as **Planting guidance**.

**Between-row spacing**:
The distance between rows, used in a **Planting Group** layout or supplied as **Planting guidance**.

**Planting warning**:
An advisory that a **Physical footprint** overlaps another or extends outside its **Bed**.

**Planting Group**:
A row or grid arrangement of **Planting**s in one **Bed**, with shared layout settings and individually adjustable members.
_Avoid_: selection (when referring to a persistent arrangement)

**Layout capacity**:
The number of intended positions in a **Planting Group**, including occupied and vacant positions.
_Avoid_: active member count

**Active member count**:
The number of **Planting**s currently present in a **Planting Group**.
_Avoid_: layout capacity

**Vacant layout position**:
An intended position in a **Planting Group** with no **Planting**, such as a gap left by removing or detaching a member.

**Multi-selection**:
A temporary selection of multiple **Garden Map** objects for a shared action; it is not a **Planting Group**.

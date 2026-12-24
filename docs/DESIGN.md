# BrachiOrang — design notes

The player is a family member: aging relatives wear dark clothing, the youngest
clings to an adult. Domestic economy and care, rather than conquest, motivate
every journey. Fictional architecture takes inspiration from Chiatura cableways,
weathered five-storey apartment blocks, old landline phones, clotheslines,
stoves and balconies of the 1990s–2000s Caucasus. It does not depict a particular
real family or ethnic group.

## World frame
Up (+Y in the local tangent frame) means toward the shell; gravity is
9.81 m/s² toward a point at (0,-1200,0). The bright central source illuminates
surfaces from below. Rooms have gravity-side floors; uncovered passages have
only grips. A fixed grip stays in world space until the corresponding hand
releases it. A transport grip moves with its vehicle. The body follows the
mean of attached grips, preserving independent hand state.

## Tutorial
1. Grab with the free hand, then transfer the rear hand.
2. Release above a practice floor; rock to walk.
3. Pick up and release the practice bottle with one foot.
4. Start everyday family missions. Gold grips are nearby; mint is occupied.
Comfort: the prototype clamps simulation timestep, but immersive motion has
not yet been tested on Quest hardware. Stop if uncomfortable.

## Next production work
- Full skinned player IK, child clinging constraints, realistic contemporary clothing.
- Hand interaction/collision and precise transfer around corners.
- More continuous missions: actual bottle feeding/rocking timer, cloth lines,
  stove temperature, paper bills and manual pressing of fruit, household inventory.
- mesh-based ruined districts, detailed suspended monorail and floorless elevator,
  spherical city horizon; richer cablecar station interactions.
- Native Quest Android OpenXR backend and platform testing; iOS signing and testing.
- Localized Georgian, Russian and Tatar dialogue and UI, with cultural review.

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
releases it. A transport grip moves with its vehicle. The body is pulled by compliant constraints toward the attached grips,
retaining velocity on release and keeping independent hand state.

## Tutorial
1. Grab with the free hand, then transfer the rear hand.
2. Release above a practice floor; rock to walk.
3. Pick up and release the practice bottle with one foot.
4. Start everyday family missions. Gold grips are nearby; mint is occupied.
Comfort: the prototype clamps simulation timestep, but immersive motion has
not yet been tested on Quest hardware. Stop if uncomfortable.

## Next production work
- Artist refinement of the existing weighted skeleton, infant clinging pose and dark clothing; full-body first-person IK.
- Hand interaction/collision and precise transfer around corners.
- Replace simplified household interaction states with precise object manipulation, physical fabrics and continuous hand/foot collision.
- Artist-built ruined districts, detailed vehicles and stations, additional navigable neighborhoods across the existing spherical horizon.
- Test and refine the native Quest OpenXR port on hardware, test WebXR on Quest Browser, sign and test iOS.
- Localized Georgian, Russian and Tatar dialogue and UI, with cultural review.


## Implemented mechanics — second playable build

The shell chart uses metres of longitude and latitude, with +Y outward.
Rendering maps chart positions and orientations to a spherical shell around
the actual central star. A fixed-step compliant mass simulation keeps each
gripped shoulder within the arm-length limit while retaining speed on release.
Physical XR controller movement displaces the body against independent fixed
anchors; the desktop assist transfers one hand at a time. Grounded head-height
changes move in the gaze direction. The two foot slots are separately occupied.
Household states track feeding, sleep, the stove, laundry, pension/payment,
fruit/juice, bread, water, and repairs. Crossing the gulf on the moving
cablecar is required before buying bread. The household HUD shows current results.

Native Quest is an experimental Maven profile: Android EGL/GLES3, OpenXR
loader, per-eye swapchains, and action spaces for Touch controllers.
The core stays Java; C is restricted to OpenXR/JNI. A real headset test is
still required, particularly for lifecycle, tracking loss and comfort.

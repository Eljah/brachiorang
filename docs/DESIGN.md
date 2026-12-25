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
releases it. A transport grip moves with its vehicle. Desktop/mobile assisted movement uses compliant constraints. XR uses a
kinematic midpoint solver; see below. Both retain independent hand state
and transition to gravity when the last hand releases.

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
the actual central star. Desktop uses a fixed-step compliant mass simulation
and a hand-transfer assist. XR uses a separate geometric solver, evaluated once
per stereo frame after both controller samples:
- One hand fixed at anchor A: free wrist F = A + S. The calibrated span S
  changes by the free controller's displacement minus the attached controller's
  displacement, in the room reference frame, scaled 1.8x for long arms.
- The torso root B = (A + F)/2 - (0, 1.4m, 0); there is a 3.6m reach cap
  and indoor floor clearance. If both grips are attached, their two actual
  anchors define the midpoint and both wrists are immobile relative to their
  anchors, regardless of real controller movement.
- A new catch is resolved before release, allowing a same-frame handover.
  After transfer, the span is recalibrated to the two virtual wrist positions
  so releasing the rear hand alone does not teleport the body. Gravity
  resumes only after the final grip releases.
- Pose validity and grip/trigger input are independent. A hidden rear controller
  contributes zero displacement until tracked again, but retains its attachment
  until a known button release. A hidden free hand freezes its span and cannot
  catch; the first recovered pose establishes a fresh motion baseline.
- Index trigger or side squeeze hold a hand; X/A operate the left/right feet.
  WebXR reads gamepad buttons and select/squeeze events, and ignores emulated
  position for catches/motion. Native OpenXR checks POSITION_TRACKED separately
  from action state. A headset without rear optical coverage cannot measure
  unobserved rear-hand motion precisely.

Grounded head-height
changes move in the gaze direction. The two foot slots are separately occupied.
Household states track feeding, sleep, the stove, laundry, pension/payment,
fruit/juice, bread, water, and repairs. Crossing the gulf on the moving
cablecar is required before buying bread. The household HUD shows current results.

Native Quest is an experimental Maven profile: Android EGL/GLES3, OpenXR
loader, per-eye swapchains, and action spaces for Touch controllers.
The core stays Java; C is restricted to OpenXR/JNI. A real headset test is
still required, particularly for lifecycle, tracking loss and comfort.

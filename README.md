# V200 Dash 2.59 — see V200-Gauge-Guide.md for styles

## EV time left

On Fuel, EV Time Left subtracts a fixed 10 Ah reserve from the reported remaining charge. A reading of 14.4 Ah gives 4.4 Ah usable. The timer divides usable Ah by average net discharge in amps. At or below the reserve it shows 0.0 Ah and 00:00. The Battery page retains the full reported reading. Engine-running intervals are excluded. Energy returned to the pack reduces net draw. The timer needs 30 seconds of valid samples. It pauses when the engine runs or the pack stops supplying net energy. The engine may start earlier.

The three buttons work like the Fuel timer and save a separate selection. The estimate uses available readings within the selected period while Dash polls the pack, including on other pages that read it. Gaps in data are excluded. The original Battery remaining (Ah) gauge remains available through + Add.

## Fuel time left

On Fuel, tap **15m**, **45m** or **90m** on the LCD Monitor face. The button turns black on contact. Release on the same button to save the selection. The selected button stays black with light LCD lettering. Long-press the upper part of the gauge to edit it. All three averages update together. Other styles show decimal hours using the selected average.

Dash displays litres left from the reported tank fraction multiplied by 38 L. For the time estimate it divides that amount by the average litres per hour. The estimate includes electric operation and idling, excludes missing intervals and subtracts no reserve. It uses available data after 30 seconds and shows the measured duration and average rate. NO FUEL USE means the average is zero. History starts over if the monitoring service restarts.

## Drive and Heater indicators

On both pages RUN lights green above zero engine RPM and STOP lights red at zero RPM. Both go gray when the RPM reading is unavailable or stale.

CLUTCH shows green when engaged, red when disengaged and gray when unavailable. All four Drive lights keep the same rim when lit. The four indicators can still be moved and resized in Edit layout.

BRAKE lights red when the PHEV controller reports its stop lamp ON circuit active. Dark red means inactive and gray means unavailable. This is a sampled command, independent of the pedal switch. It cannot confirm bulb operation, identify the cause of each command or capture every short pulse. Regenerative activation has not yet been verified on the road.


## Fuel pressure

Fuel Pressure reads absolute fuel rail pressure (PSIA) from engine PID 0159. Some vehicles do not provide this reading. Dash checks support on connection when the gauge is visible and skips unsupported polling until reconnection. Unavailable means no data. A blank bar does not indicate zero pressure.

## Battery and Heater readings

DC-DC shows measured 12 V converter output in amps on a 0–150 A dial. Inlet, Target and Outlet on Heater now use 0–100°C in place of the previous saved 40–80°C range.

## Engine

PEDAL shows relative accelerator pedal position (015A). THROTTLE shows absolute throttle plate position (0111). The two readings can differ, including at zero RPM. Servo duty remains available under Edit layout and + Add.

Tap **Engine** after **Fuel**. The large dials show RPM, engine load, coolant temperature and estimated fuel flow. The digital meters show intake air temperature, manifold pressure, air flow, throttle position, ignition advance, injector pulse width, both fuel trims, knock retard, valve timing and idle target. The rolling counter shares recorded engine hours with the other pages. The lower bars show fan duty, purge duty, accelerator pedal position and engine ECU voltage.

In electric drive, RPM and fuel flow can both read zero while the engine computer continues to report data. A green flash marks an update even if the value stays the same. Use **Edit layout** and **+ Add** to put these readings on other pages.


Personal landscape Android dashboard for the paired Maxi V200 and 2018 Outlander PHEV. The app reads diagnostic data while the screen is awake. It has no Internet permission, Play dependency, or Torque runtime dependency.

## Using it

Open V200 Dash. Tap a page at the top or swipe horizontally. The app remembers the page. Each page polls the requests it needs, plus engine and fuel readings. A small muted green dot flashes for 135 ms on fresh data, including unchanged values. On the combined Drive gauge with a switchboard dial and red digits, the needle shows calculated load and the digits show engine RPM. The original Drive load gauge shows current calculated load and RPM in matching yellow type. The upper dot is for load and the lower one is for RPM. The page scheduler reuses exact response filters and batches up to three read requests to distinct ECUs. Repeated incomplete groups fall back to individual reads on that page. One second is a target. Bluetooth latency, ECU availability, background meter samples and switching pages can lengthen intervals. There is no 500 ms minimum page interval. 
The Drive and Fuel generator dials and LED bars use 10 kW labels when set to 0–80 kW.

## Power and background operation

Power Link 2.1 listens for charger changes while enabled in Android accessibility settings. After 30 seconds without power it puts the screen to sleep. Reconnecting cancels the timer, wakes the tablet and opens V200 Dash at the last page.

After opening Dash, vehicle polling continues while the tablet is awake, even after going Home or swiping the app out of Recents. Tap the ongoing notification to return. Screen sleep pauses readings and releases the adapter. Waking resumes readings. Android can still stop the service. Use Settings, Apps, V200 Dash, Force stop to release the adapter while awake for another diagnostic app. Reopen Dash to restart monitoring.

## Select gauges directly

Long-press a gauge to check it, then tap other gauge faces or checkboxes to include or exclude them. Select **Style**, **Scale range** (same units only) or **Delete**. Tap **Done** or Back to leave selection. Editing the layout is separate.

## Reset trip fuel

Long-press **Fuel Used** on any live page, tap **Reset fuel** and confirm **Reset** to zero the shared trip counter. Lifetime fuel, engine hours and tank level stay unchanged. Use the toolbar for style, scale and deletion. The full Fuel page is available for positioning gauges.

## Fuel level

Fuel level (%) reads the car’s tank percentage via OBD service 01 PID 2F. It requests an update about once a second on the active page. A missing reply never counts as an empty tank. Resetting Fuel Used leaves this reading alone.

## Create a custom page

While parked, tap **Pages +**, then **+ New page**. Enter a unique name and tap **Create**. The blank page opens in Edit layout. Tap **+ Add** to choose from all 88 gauges and indicators. Tap **Clear** to deselect the new gauges if you want to use Auto size. Tap **Save** to keep your layout.

Swipe past Engine to see your custom pages, or tap **Pages +** to open any page by name. You can rename or delete custom pages there. Creating a page saves its name immediately. Cancel discards layout changes and keeps the page. Reset on a custom page returns it to a blank grid and can be undone before saving. Each page keeps its own settings.

## Add, remove and edit several gauges

While parked, tap **Edit layout** and **+ Add**. Search by reading or page and check one or more items. Tap **Add** to place them. A reading can appear once per page. If the additions cannot fit in free space, the page automatically rearranges. Undo reverses that entire step.

Use the upper-left checkboxes to select a group. Drag a checked gauge to move the group. Use the corner, pinch or − and + to resize together. **Match size** uses the last checked gauge as the reference and leaves unchecked gauges and status lights fixed. **Style** offers shared options for numeric gauges. Uncheck fixed indicators first. Long-press a gauge outside Edit layout and tap Scale range to change several scales together.

From the live dashboard, long-press a gauge, tap **Delete** and confirm. Fixed indicators can be selected for deletion. This saves the removal immediately on this page only. In Edit layout, tap a gauge face and tap **Delete**, or check several gauges to remove them together. With nothing selected, **Delete…** opens a checklist of every gauge on the page, including hidden ones. Tap **Save** to keep the removal. They remain in the library. **Clear** deselects the group and brings back **+ Add**. On built-in pages, **Reset** restores the factory gauge list and positions. **Undo** reverses a change, **Cancel** discards the editing session and **Save** keeps the result on this page.

## Editing a layout

While parked, open a page and tap Edit layout. Drag a gauge or indicator to move it. Pull its blue corner, pinch, or use the minus and plus buttons to resize it. Each item keeps its proportions. Undo reverses recent edits. Reset restores the factory gauge list, positions and sizes on this page. Save applies the layout and locks the controls. Cancel or Android Back discards unsaved edits. Switching pages and resetting the fuel counter are disabled until editing ends. Items are kept on screen but can overlap. Reset is available if one covers another.

## Needle movement

On every page, needles and full LED bars sweep toward the latest reading over 600 ms. Dual gauges animate current and peak bars separately. If a new reading arrives mid-sweep, movement continues from the current position. The digital numbers, indicator lamps and green update dots follow received samples immediately. The first valid reading after a gap appears directly.

## Drive refreshes

Drive alternates four groups on Bluetooth and USB when the standard readings are present.

1. Front shaft and torque, generator, RPM with RUN and STOP
2. Rear shaft and torque, engine load, BRAKE
3. Front shaft and torque, generator, CLUTCH
4. Rear shaft and torque, engine load, BRAKE

On Bluetooth, Drive sends the RPM request between the front motor and generator requests in one batch. The app reads the expected eight or nine adapter records together, including progress notifications. Only matching ECU and PID replies count as readings. USB keeps the original timing.

Shaft and torque come from the same response on each axle. The app displays each group together. Fuel tracking can add time after the first group. If BRAKE is removed, CLUTCH takes its place. Other combinations of sensors may use the general scheduler.

Repeated incomplete groups switch to individual reads in the same rotation. DashRate checks all twelve replies, including repeated samples. Shaft logs include receipt intervals for the first 300 cycles. Schedule 4 uses alternating axles. The first cycle includes filter setup.

## Automatic Bluetooth pacing

Each page starts at 55 ms per request and adapts independently. Every five consecutive complete refreshes on that page reduce the target by 2 ms, down to zero added delay. A group of requests shares an exchange and the pacing budget scales with the group size. Even at zero, the app waits for the V200 reply or timeout before advancing. Actual refresh times depend on the adapter and vehicle.

An incomplete Bluetooth pass increases the target by 5 ms and adds 5 ms to a minimum pause before each exchange. The app uses the longer of that pause and the remaining scheduled wait. Five clean passes reduce both by 2 ms. Both are capped at 200 ms. Missed and deferred passes reset the success counter. A pass with an intentionally deferred request does not increase the delay. Repeated incomplete groups revert to individual reads. Three empty individual replies can trigger a 60-second retry delay for that request.

Settings persist separately for each page while the dashboard is running. A reconnect clears success counters. Stopping and reopening monitoring resets all intervals. USB stays at 100 ms.

## Reading the measurements

RPM is checked on every pass through Cooling, Drive or Fuel, and less frequently elsewhere. Fuel is evaluated on each Fuel pass. Other screens sample fuel in the background. The DashRate log reports completed passes, including timing and the number of fresh readings, for the first 300 passes after a page opens and for later incomplete passes. The first pass includes filter setup. Subsequent readings on the same page use the longest per-gauge interval for the gap field. A response that contains several readings counts as one reply. RPM and calculated totals are counted in fresh readings separately from the main dashboard requests. A dash or grey lamp means unavailable. Live means at least one recent ECU response. Readings expire after 15 seconds. Peak readings are for the current activity.

Use only one diagnostic app with the adapter at a time. The app first tries a matching USB adapter when opening a connection. Otherwise it uses the paired Bluetooth name configured in DashService.java. With the dashboard open, plug in the V200 and choose V200 Dash as the default USB handler if Android asks. The dashboard checks USB availability between reads and during Bluetooth retries. USB takes priority once authorized. Unplugging returns to Bluetooth. If a USB session fails, reconnect the cable to try USB again. Closing and reopening preserves saved totals. Clearing app data or uninstalling returns the counters to zero.

## Meter history

Engine time, cumulative fuel, estimated fuel, unknown duration and trip offset start at zero. Fuel reset changes the displayed trip offset after confirmation. No ongoing sync with Torque.

Engine time counts consecutive running samples within 15 seconds. Fuel uses ECU flow when available and otherwise estimates from airflow and injector activity using 14.7 air-to-fuel ratio and 745 g/L petrol density. Zero RPM reports zero fuel. Gaps over ten seconds and changes of calculation method are excluded from fuel integration. Treat totals as estimates. No background logging or fault-code tools are included.

## Public export and local configuration

This standalone source export starts with a fresh Git history. It removes machine-specific paths, signing details, the original adapter identifier and recorded starting totals. Previously saved readings still take precedence. The frame parser is unchanged.

For Bluetooth, replace `YOUR_PAIRED_V200_NAME` in `DashService.java` locally with the exact paired adapter name. Keep that edit private. USB detection works independently.

Both PowerShell 7 scripts read these environment variables from your local session.

- `JAVA_HOME` points to the JDK root. Use JDK 17 for `build259.ps1` or JDK 25 for `build.ps1`.
- `V200_TOOLS` contains `r8.jar`. Set `V200_BUILD_TOOLS` to the Android build-tools directory containing aapt2, zipalign and lib/apksigner.jar.
- `V200_ANDROID_JAR` points to the Android platform android.jar.
- `V200_KEYSTORE` points to your own keystore outside the repository. Set `V200_KEY_ALIAS` to your signing alias. Enter passwords at the signer prompt. An update to an installed app requires its original signing identity.

The scripts retain their respective output paths, `../outputs/V200-Dash-2.59.apk` and `../outputs/V200-Dash.apk`. Keep generated files outside commits.

The tests directory contains standalone Java protocol test programs and fixtures. Compile them against classes11 after building, then run each test class with the tests folder as its argument. See assets/NOTICE.txt and assets/LICENSE-CC-BY-SA-4.0.txt for the adapted OBDb definitions and licensing.















































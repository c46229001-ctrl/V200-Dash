# V200 Dash 2.59 gauge guide

## EV time left

On Fuel, EV Time Left subtracts a fixed 10 Ah reserve from the reported remaining charge. A reading of 14.4 Ah gives 4.4 Ah usable. The timer divides usable Ah by average net discharge in amps. At or below the reserve it shows 0.0 Ah and 00:00. The Battery page retains the full reported reading. Engine-running intervals are excluded. Energy returned to the pack reduces net draw. The timer needs 30 seconds of valid samples. It pauses when the engine runs or the pack stops supplying net energy. The engine may start earlier.

The three buttons work like the Fuel timer and save a separate selection. The estimate uses available readings within the selected period while Dash polls the pack, including on other pages that read it. Gaps in data are excluded. The original Battery remaining (Ah) gauge remains available through + Add.

## Fuel time left

On Fuel, tap **15m**, **45m** or **90m** on the LCD Monitor face. The button turns black on contact. Release on the same button to save the selection. The selected button stays black with light LCD lettering. Long-press the upper part of the gauge to edit it. All three averages update together. Other styles show decimal hours using the selected average.

Dash displays litres left from the reported tank fraction multiplied by 38 L. For the time estimate it divides that amount by the average litres per hour. The estimate includes electric operation and idling, excludes missing intervals and subtracts no reserve. It uses available data after 30 seconds and shows the measured duration and average rate. NO FUEL USE means the average is zero. History starts over if the monitoring service restarts.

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

## Gauge styles

Inlet, Outlet and Target LED bars use 10°C labels for spans of 10 to 200°C divisible by ten. Other spans use automatic spacing.

While parked, long-press any numeric gauge and tap Style. Choose This gauge, Apply to page or Small gauges, then tap a style. Single digital is the red seven-segment readout. Small gauges appears when some gauges have a long edge at least 15% shorter than the largest on the page. It applies once and leaves the larger faces unchanged. Engine hours has its own picker and stays separate from page-wide style changes. Original restores the standard face.

| Page | Reading | Source and unit | Available styles |
| --- | --- | --- | --- |
| Cooling and Fuel | Engine hours | Running time tracked by the app in hours | General instruments and three rolling counters |
| Drive | Front and rear shaft | Mechanical power calculated from torque and speed in kW | General instruments |
| Drive | Front and rear torque | Signed motor torque in lb-ft | General instruments |
| Drive and Fuel | Generator power | Power from generator torque and speed in kW, displayed with the sign reversed on all pages | General instruments |
| Fuel | Generator RPM | Generator shaft speed from its controller | General instruments |
| Drive and Fuel | Engine load | OBD PID 04 calculated load in percent | General instruments and load panel |
| Drive | RPM on the load gauge | Separate engine speed from OBD PID 0C | Main digital reading on combined switchboard, edgewise and panel faces |
| Heater | Heater, AC compressor and engine | Heater power in watts, compressor power in kW and coolant temperature in °C | General instruments |
| Battery | Charge, health, capacity, voltage, cell spread, current, power and temperature | Existing readings, signs, units and precision | General instruments |
| Cooling | Fan and pump duty, pump speed and temperatures | Percent, rpm and °C | General instruments |
| Tires | Four pressures and four wheel temperatures | psi and °C. FL and FR are front left and right. RL and RR are rear left and right. | General instruments |
| Heater | Inlet, outlet, target, temperature difference, blower level and target, pump drive | °C, ECU steps and % | General instruments |
| Fuel | Fuel flow, fuel used and engine speed | L/hr, L and rpm | General instruments |
| Other tiles | Relays, contactor and status lamps | Existing readings and units | Original display |

## Minimum and maximum

Long-press the gauge and tap Scale range at the top. Check any other gauges on this page with the same unit. Enter a minimum, maximum or both, then tap Save. A blank field keeps the current limit for each gauge. Signed values and decimals are supported. Maximum must be greater than minimum. Reset range restores the original limits for each checked gauge on this page.

Scale settings are independent of group style choices. They affect dial markings, needle travel and bargraphs. Values beyond the selected range stop the pointer at an endpoint. Digital readings, rolling engine hours and session highs and lows retain their actual values. Single digital shows the custom limits in the footer when that space is free. Styles without a scale keep the setting for when you switch back to a dial.

## Alignment in Edit layout

A blue grid appears behind the gauges. Drag a gauge near a matching edge or center of another gauge to line them up. A dashed green guide marks each snapped axis. Nearby gauge edges and centers take priority over grid lines. Drag the resize handle or pinch to align the moving edges while keeping proportions. Manual moves and resizing can still overlap other gauges.

Tap Snap on for free positioning with the grid still visible. Tap Snap off to turn snapping back on. Snapping starts on each time you enter Edit layout. Undo reverses one edit and Cancel restores the saved page.

## Sizing a page

Tap Edit layout, then Auto size. The app compares row and column layouts to find the largest common long edge that fits in dashboard order. It arranges the lights along the right or bottom edge. Narrow gauges retain their proportions. This can move gauges and resize individual items in either direction.

To use a specific gauge as the size reference, select it and tap Match size. The app reduces the target size if necessary. Indicator lights stay in place with Match size.

Use Undo to reverse a step, Cancel to discard the edit session, or Save to keep this page’s layout.

## Fuel pressure

Fuel Pressure reads absolute fuel rail pressure (PSIA) from engine PID 0159. Some vehicles do not provide this reading. Dash checks support on connection when the gauge is visible and skips unsupported polling until reconnection. Unavailable means no data. A blank bar does not indicate zero pressure.

## Battery and Heater readings

DC-DC shows measured 12 V converter output in amps on a 0–150 A dial. Inlet, Target and Outlet on Heater now use 0–100°C in place of the previous saved 40–80°C range.

## Engine hours

The red wheel advances one tenth every six minutes of recorded engine operation. The other wheels carry when the digit changes. The original numeric display retains two decimal places. Changing the style or resetting trip fuel leaves the total intact.

The app starts from its saved total or zero on first use. It adds time between consecutive positive engine-speed samples up to 15 seconds apart. A zero or missing RPM interrupts accumulation. It cannot count time when the app is disconnected or stopped. The vehicle’s lifetime hours may differ.

## Other instruments

The 18 general styles include switchboard, edgewise, panel, LED bargraph, digital and LCD faces. Pointers stop at the scale ends. A digital face can show readings outside that range. The new generator speed faces have signed scales. Color bands illustrate scale position or direction and have no calibrated alarm function.

Dual bars show current and session high. The inner concentric bar is the high. Dual numeric displays show current and high. Triple numeric and LCD displays add the low. Highs and lows use valid readings observed during this dashboard session. The load panel represents calculated engine load.

The synchroscope and gate indicator simulate AC phase difference and gate opening on the computer only. The vehicle supplies neither signal. None of the styles changes polling or adapter settings.

The designs group similar models by face. References include Weschler’s [analog meters](https://www.weschler.com/product-category/weschler-products/analog-meters/), [Type 240 counters](https://www.weschler.com/wp-content/uploads/2018/05/Weschler-ETM-Type-240-0rev1.pdf), [bargraphs](https://www.weschler.com/product-category/weschler-products/digital-bargraph-meters/) and [digital meters](https://www.weschler.com/product-category/weschler-products/digital-power-meters/).






































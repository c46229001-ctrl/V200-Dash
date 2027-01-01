package local.v200;

import java.util.HashMap;

/** Per-page pacing for one monitoring session. USB keeps its original interval. */
final class PagePace {
    static final int MAX_MS=200, STEP_MS=5, RECOVERY_MS=2, CLEAN_PASSES=5;
    private static final class State {
        int ms=55, clean, quiet;
    }
    // Page IDs survive renaming and can be sparse after deleting pages.
    private final HashMap<Integer,State> pages=new HashMap<>();
    private State state(int page){return pages.computeIfAbsent(page,id->new State());}

    int interval(int page,boolean bluetooth){return bluetooth?state(page).ms:100;}
    int pause(int page,boolean bluetooth){return bluetooth?state(page).quiet:0;}
    void reconnected(){for(State s:pages.values())s.clean=0;}

    int finish(int page,boolean bluetooth,boolean missed,boolean deferred){
        if(!bluetooth)return 100;
        State s=state(page);
        if(deferred){
            s.clean=0;
        }else if(missed){
            s.clean=0;
            s.ms=Math.min(MAX_MS,s.ms+STEP_MS);
            // A reply can already take longer than the target. Require an actual
            // pause in that case, so even a miss at zero causes a real slowdown.
            s.quiet=Math.min(MAX_MS,s.quiet+STEP_MS);
        }else if(s.ms>0 && ++s.clean>=CLEAN_PASSES){
            s.clean=0;
            s.ms=Math.max(0,s.ms-RECOVERY_MS);
            s.quiet=Math.max(0,s.quiet-RECOVERY_MS);
        }
        return s.ms;
    }

    static long waitMillis(long scheduled,long now,int minimumPause){
        return Math.max(scheduled-now,(long)minimumPause);
    }
}

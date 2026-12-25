package workshop;

// Editable visual starting points. Applying one never grants parts or skips server-side cost checks.
final class Patterns {
    static final String[] NAMES={"АК-47","АК-74","АК-12","M4A1","M16","SCAR","AUG","MP5","UMP45","Vector","Пистолет","Дробовик","Пулемёт","Снайперская"};
    static final Kit[] KITS={
        new Kit(2,1,1,0,0,0,0,0,3,0,1,0),
        new Kit(1,1,1,0,1,0,1,2,3,0,1,0),
        new Kit(1,1,0,3,1,2,2,0,3,0,3,1),
        new Kit(1,1,0,1,0,1,1,0,4,1,2,1),
        new Kit(1,0,1,0,1,0,2,0,4,2,0,0),
        new Kit(2,0,0,3,1,2,1,1,4,0,3,1),
        new Kit(1,0,1,2,0,1,0,2,5,0,0,0),
        new Kit(0,1,0,0,0,0,0,0,2,1,2,0),
        new Kit(0,0,0,1,2,1,1,0,2,0,0,0),
        new Kit(0,1,1,3,0,2,2,1,2,1,3,1),
        new Kit(0,0,0,0,0,0,0,0,1,1,0,0),
        new Kit(2,0,1,0,0,0,0,0,6,0,1,0),
        new Kit(1,1,1,1,1,1,2,2,7,0,3,2),
        new Kit(2,0,1,2,2,0,2,2,7,2,0,2)
    };
}

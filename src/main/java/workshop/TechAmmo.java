package workshop;

enum TechAmmo {
    LASER("ammo_laser","Спектр • Энергопулемёт"),
    PLASMA("ammo_plasma","Феникс • Плазменный дробовик"),
    SONIC("ammo_sonic","Резонанс"),
    EMP("ammo_emp","ЭМ-пускатель"),
    RAIL("ammo_rail","Пробой");

    final String id,hint;
    TechAmmo(String id,String hint){this.id=id;this.hint=hint;}
    static TechAmmo of(Tech.Rifle r){
        return switch(r){
            case SPECTRUM,SUPPORT -> LASER;
            case PHOENIX,SCATTER -> PLASMA;
            case RESONANCE -> SONIC;
            case EMP -> EMP;
            case RAIL -> RAIL;
        };
    }
    static int retained(Tech.Rifle before,Tech.Rifle after,int left,int cap){
        return of(before)==of(after)?Math.clamp(left,0,cap):0;
    }
}

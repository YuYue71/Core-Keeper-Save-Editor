import java.util.*;

/** Persistent IDs and short labels verified from installed 1.3.1 assets. No game assets are bundled. */
final class PetTalents {
    record Entry(String id,String name,String sourceName){}
    static final List<Entry> ENTRIES=List.of(
        new Entry("{\"m_low\":7589906886831353903,\"m_high\":-7349554998440607813}","施加黏液","ApplySlime"),
        new Entry("{\"m_low\":7819589718969384649,\"m_high\":-8739748398440057365}","降低召喚物魔力保留","MinionReducedManaReservation"),
        new Entry("{\"m_low\":-2282015430144468774,\"m_high\":-8599621213344955638}","召喚物暴擊機率","MinionCritChance"),
        new Entry("{\"m_low\":4869690473316630053,\"m_high\":-824213267480944885}","召喚物對首領傷害","MinionBossDamage"),
        new Entry("{\"m_low\":5900914456210419271,\"m_high\":-8552211543027376743}","暈眩持續時間","StunDuration"),
        new Entry("{\"m_low\":-7816892980428027853,\"m_high\":-5478492889093025877}","施加暈眩","ApplyStun"),
        new Entry("{\"m_low\":8220308759337674347,\"m_high\":3536689383200607163}","魔法傷害","MagicDamage"),
        new Entry("{\"m_low\":-2795608789525252247,\"m_high\":-8872816955769287111}","近戰傷害","MeleeDamage"),
        new Entry("{\"m_low\":6495437386425573698,\"m_high\":-3766109917861162581}","施加濕滑","ApplySlippery"),
        new Entry("{\"m_low\":-3673654194400516222,\"m_high\":3225954499535854923}","橙色光芒","OrangeGlow"),
        new Entry("{\"m_low\":4072613215653003215,\"m_high\":3305256975664800441}","依目標剩餘生命增加傷害","DamageBasedOnTargetRemainingHealth"),
        new Entry("{\"m_low\":6648634836098355441,\"m_high\":7508051661574355992}","召喚物傷害","MinionDamage"),
        new Entry("{\"m_low\":1627061282096164486,\"m_high\":1543916118174065034}","施加燃燒","ApplyBurn"),
        new Entry("{\"m_low\":-8744650608095991181,\"m_high\":7313276361520989211}","暴擊機率","CritChance"),
        new Entry("{\"m_low\":3320370545979885883,\"m_high\":3940731964553857658}","寵物命中時回復主人生命","LifeToOwnerOnPetHit"),
        new Entry("{\"m_low\":366007764819022775,\"m_high\":-2542137796346993397}","召喚物暴擊傷害","MinionCritDamage"),
        new Entry("{\"m_low\":-507721379043592810,\"m_high\":-331745110523554229}","召喚物命中時回復主人生命","LifeToOwnerOnMinionHit"),
        new Entry("{\"m_low\":4063429500947742654,\"m_high\":1190218344026386250}","魔力恢復","ManaRegeneration"),
        new Entry("{\"m_low\":-8560018132623644542,\"m_high\":1145552518110343528}","消耗燃燒效果機率","ChanceToConsumeBurning"),
        new Entry("{\"m_low\":4225764137698982336,\"m_high\":1487294283636126331}","藍色光芒","BlueGlow"),
        new Entry("{\"m_low\":-6263203469977964604,\"m_high\":2074744626089524105}","近戰攻擊速度","MeleeAttackSpeed"),
        new Entry("{\"m_low\":-5898328940756317478,\"m_high\":-5348627157225213911}","投射物穿透","PiercingProjectiles"),
        new Entry("{\"m_low\":-5407661571484303633,\"m_high\":-4804727240756795912}","三倍傷害機率","ChanceToDealTripleDamage"),
        new Entry("{\"m_low\":-8506033818382032876,\"m_high\":-407185014375433526}","對暈眩目標傷害","DamageIncreaseAgainstStunned"),
        new Entry("{\"m_low\":685757215757372367,\"m_high\":-6950047043562175013}","遠程攻擊速度","RangeAttackSpeed"),
        new Entry("{\"m_low\":7558320180160151244,\"m_high\":5229810814025676104}","召喚物攻擊速度","MinionAttackSpeed"),
        new Entry("{\"m_low\":7324154695724644660,\"m_high\":8024736325342411563}","暴擊傷害","CritDamage"),
        new Entry("{\"m_low\":6450547889477640137,\"m_high\":1218283952486149848}","對首領傷害","BossDamage"),
        new Entry("{\"m_low\":-5745195650679374368,\"m_high\":5394084224658243771}","施加輻射傷害","ApplyRadiationDamage"),
        new Entry("{\"m_low\":6067701345767479472,\"m_high\":-8530424135910451398}","投射物碎裂機率","ChanceToShatterProjectiles"),
        new Entry("{\"m_low\":-2849582540308324263,\"m_high\":2363590923125378618}","攻擊回復魔力機率","ChanceToGainManaOnAttack"),
        new Entry("{\"m_low\":2644799080368639753,\"m_high\":9105912822975265384}","移動速度","MovementSpeed"),
        new Entry("{\"m_low\":-5497679387397327610,\"m_high\":-1049211876307671718}","暈眩與定身減免","StunAndSnareReduction"),
        new Entry("{\"m_low\":-4421295483158424015,\"m_high\":2064455880612759882}","遠程命中擊退機率","RangeHitKnockbackChance"),
        new Entry("{\"m_low\":2248567901006535253,\"m_high\":712957336984366027}","施加中毒","ApplyPoison"),
        new Entry("{\"m_low\":-1768539350804124088,\"m_high\":-8479507131570206279}","額外碎裂投射物","ExtraShatteredProjectile"),
        new Entry("{\"m_low\":7107844850321348951,\"m_high\":2314492864083646633}","遠程傷害","RangeDamage"));
    static String name(String id){return ENTRIES.stream().filter(e->e.id.equals(id)).map(Entry::name).findFirst().orElse("未識別詞條");}
    static List<Object> options(ReferenceLibrary library,int version){
        Map<String,Object> out=new LinkedHashMap<>();
        if(version==18)for(Entry e:ENTRIES)out.put(e.id,Map.of("id",e.id,"name",e.name,"sourceName",e.sourceName));
        for(var sample:library.samples.values())if(sample.kind().equals("item")&&sample.version()==version)for(Object group:PetCodec.talents(sample.aux()))for(Object value:(List<?>)EditOperations.obj(group).get("entries")){
            String id=EditOperations.obj(value).get("id").toString();out.putIfAbsent(id,Map.of("id",id,"name",name(id),"sourceName","存檔已知詞條"));
        }return new ArrayList<>(out.values());
    }
    static boolean known(ReferenceLibrary library,int version,String id){return options(library,version).stream().map(EditOperations::obj).anyMatch(e->e.get("id").equals(id));}
}

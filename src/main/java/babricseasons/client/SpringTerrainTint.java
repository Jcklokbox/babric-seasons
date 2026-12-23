package babricseasons.client;

import babricseasons.season.*;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.block.Block;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.source.BiomeSource;

/** Local, render-only spring colour. Never samples the currently logged-in world in place of a supplied view. */
public final class SpringTerrainTint {
    private SpringTerrainTint() {}
    private static final ThreadLocal<State> LOCAL=ThreadLocal.withInitial(State::new);
    private static final class State {
        int depth,rawDepth,stamp=1,bx,by,bz;
        BlockView view;
        final int[] columnStamp=new int[18*18], snow=new int[18*18], solid=new int[18*18],
            climateStamp=new int[25], climate=new int[25];
        void reset(){view=null;if(++stamp==0){java.util.Arrays.fill(columnStamp,0);java.util.Arrays.fill(climateStamp,0);stamp=1;}}
        void prepare(BlockView v,int x,int y,int z){
            int a=x&~15,b=y&~15,c=z&~15;
            if(v!=view||a!=bx||b!=by||c!=bz){reset();view=v;bx=a;by=b;bz=c;}
        }
        int node(BiomeSource src,int ix,int iz) {
            int k=ix+5*iz;
            if(climateStamp[k]!=stamp){
                SeasonWeatherContext.beginVanillaBiomeQuery();
                try{Biome b=src.getBiome(bx+4*ix,bz+4*iz);climate[k]=b!=null&&b.canSnow()?255:0;}
                finally{SeasonWeatherContext.endVanillaBiomeQuery();}
                climateStamp[k]=stamp;
            }
            return climate[k];
        }
        int climateAt(int x,int z) {
            BiomeSource src=view.method_1781();if(src==null)return 0;
            int ix=(x-bx)>>2,iz=(z-bz)>>2,u=x&3,v=z&3;
            int a=node(src,ix,iz),b=u==0?a:node(src,ix+1,iz);
            int c=v==0?a:node(src,ix,iz+1),d=v==0?b:u==0?c:node(src,ix+1,iz+1);
            return ((a*(4-u)+b*u)*(4-v)+(c*(4-u)+d*u)*v+8)>>4;
        }
        int column(int x,int z){
            int k=(x-bx+1)+(z-bz+1)*18;
            if(columnStamp[k]!=stamp){int s=0,b=0;
                for(int h=Math.max(0,by-7);h<=Math.min(127,by+16);h++){
                    int id=view.getBlockId(x,h,z),bit=1<<(h-by+7);
                    if(id==Block.SNOW.id||id==Block.SNOW_BLOCK.id)s|=bit;
                    else if(id!=Block.LEAVES.id&&id>=0&&id<Block.BLOCKS_OPAQUE.length&&Block.BLOCKS_OPAQUE[id])b|=bit;
                }
                snow[k]=s;solid[k]=b;columnStamp[k]=stamp;
            }
            return k;
        }
        int evidence(int k,int i,boolean canopy){
            int bits=snow[k];if(bits==0)return 0;
            if((bits & (3<<i))!=0)return 255; // level with or directly above the vegetation
            if(!canopy)return 0;
            int below=(1<<i)-1, s=bits&below;
            if(s==0)return 0;
            int p=31-Integer.numberOfLeadingZeros(s),dist=i-p;
            if(dist>7 || (solid[k] & below & (-1<<p))!=0)return 0;
            return 255-23*dist; // no frost bleeding up through a roof; taper on taller open branches
        }
        int directEvidence(int x,int y,int z,boolean canopy) {
            for(int offset=1;offset>=(canopy?-7:0);offset--){
                int h=y+offset;if(h<0||h>=128)continue;
                int id=view.getBlockId(x,h,z);
                if(id==Block.SNOW.id||id==Block.SNOW_BLOCK.id)return offset>=0?255:255+23*offset;
                if(offset<0&&id!=Block.LEAVES.id&&id>=0&&id<Block.BLOCKS_OPAQUE.length&&Block.BLOCKS_OPAQUE[id])break;
            }
            return 0;
        }
        int coverAt(int x,int y,int z,boolean canopy){
            int i=y-by+7,sum=0,center=0;
            for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
                int e=depth>0?evidence(column(x+dx,z+dz),i,canopy):directEvidence(x+dx,y,z+dz,canopy);
                sum+=e*(dx==0?2:1)*(dz==0?2:1);if(dx==0&&dz==0)center=e;
            }
            int q=(sum+8)>>4;
            return Math.max((center*2+1)/3,(q*(510-q)+127)/255);
        }
    }
    public static void enterBuild(){State s=LOCAL.get();s.depth++;s.reset();}
    public static void leaveBuild(){State s=LOCAL.get();s.reset();if(s.depth>0)s.depth--;}
    // A StationAPI interpolator has a cross-query x/z-only cache. It must see raw
    // colormap values, never a tint specific to y, snow cover, season or a world.
    public static boolean wantsRawBase(){return LOCAL.get().rawDepth!=0;}
    public static void enterRaw(){LOCAL.get().rawDepth++;}
    public static void leaveRaw(){LOCAL.get().rawDepth--;}

    /** Apply season only after native biome interpolation. Custom coordinates, species and alpha survive. */
    public static int sample(BlockView v,int x,int y,int z,boolean canopy,boolean tall,Operation<Integer> original) {
        World w=v instanceof World actual?actual:v instanceof SeasonWorldViewProvider p?p.babricSeasons$world():null;
        if(w==null)return original.call(v,x,y,z); // no climate or snow taken from unrelated live world
        boolean scope=SeasonVisualContext.world()!=w;
        if(scope)SeasonVisualContext.pushWorld(w);
        State s=LOCAL.get();
        try{
            int base;
            s.rawDepth++;
            try {base=original.call(v,x,y,z);}finally{s.rawDepth--;}
            SeasonProfile p=SeasonVisualContext.profile(w);
            if(p==null || tall && v.getBlockMeta(x,y,z)==0)return base;
            int palette=canopy?p.foliageColor():p.grassColor();
            if(y>=0&&y<128&&p==Season.SPRING.profile()){
                if(s.depth==0)s.reset(); // a repeated direct query must see an edit, even in the same tick
                s.prepare(v,x,y,z);
                int climate=s.climateAt(x,z);
                boolean safe=!(v instanceof World)||w.isRegionLoaded(x-1,y,z-1,x+1,y,z+1);
                int cover=climate==255||!safe?0:s.coverAt(x,y,z,canopy);
                int cold=Math.max(climate,cover);
                if(cold!=0)palette=SeasonColor.blend(palette,canopy?Season.WINTER.profile().foliageColor():Season.WINTER.profile().grassColor(),cold);
            }
            return (base & 0xFF000000) | SeasonColor.blendWithSeason(base,palette);
        }finally{if(s.depth==0)s.reset();if(scope)SeasonVisualContext.popWorld();}
    }
}

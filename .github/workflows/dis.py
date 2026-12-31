import subprocess,sys,glob,os
cp=sys.argv[1]
extra=subprocess.run("find ~/.gradle client-fabric -name '*fabric-screen-api*.jar' | head -3",shell=True,capture_output=True,text=True).stdout.split()
cp=cp+':'+':'.join(extra)
for c in ['net.minecraft.nbt.NbtSizeTracker','net.minecraft.nbt.NbtOps','net.fabricmc.fabric.api.client.screen.v1.Screens','net.minecraft.client.gui.screens.social.EntityPortraitWidget','net.minecraft.client.gui.screens.inventory.EffectsInInventory']:
    r=subprocess.run(['javap','-cp',cp,c],capture_output=True,text=True); print(r.stdout or r.stderr)

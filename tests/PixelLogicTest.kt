import com.example.pixelforge.PixelLogic
fun main() {
 var count=0
 fun test(name:String, block:()->Boolean) { check(block()) { name }; println("PASS $name"); count++ }
 for(n in 1..10) test("fill uniform $n") { val a=IntArray(n*n); PixelLogic.fill(a,n,n,0,0,7); a.all{it==7} }
 for(n in 2..10) test("fill boundary $n") { val a=IntArray(n*n){if(it%n==1) 9 else 0}; PixelLogic.fill(a,n,n,0,0,7); a.indices.all{a[it]==when(it%n){0->7;1->9;else->0}} }
 for(n in 1..10) test("stroke diagonal $n") { val a=IntArray(n*n); PixelLogic.stroke(a,n,n,n-1,n-1,0 to 0,1,7); a.indices.all{a[it]==if(it/n==it%n) 7 else 0} }
 for(n in 1..8) test("brush clipping $n") { val a=IntArray(64); PixelLogic.stroke(a,8,8,0,0,null,n,7); a.count{it==7}==(n-n/2)*(n-n/2) }
 test("erase transparency") { val a=IntArray(4){-1}; PixelLogic.stroke(a,2,2,1,1,null,1,0); a.contentEquals(intArrayOf(-1,-1,-1,0)) }
 test("fill same color") { val a=IntArray(4){3}; PixelLogic.fill(a,2,2,0,0,3); a.all{it==3} }
 test("fill outside") { val a=IntArray(4); PixelLogic.fill(a,2,2,-1,0,3); a.all{it==0} }
 test("stroke outside") { val a=IntArray(4); PixelLogic.stroke(a,2,2,2,0,null,1,3); a.all{it==0} }
 for(n in listOf(0,1,64,127,128,192,254,255)) test("nearest gray $n") { val c=(n shl 16) or (n shl 8) or n; PixelLogic.nearest(c,intArrayOf(0,0xFFFFFF))==if(n<128) 0 else 0xFFFFFF }
 test("nearest alpha") { PixelLogic.nearest(0x80101010.toInt(),intArrayOf(0,0xFFFFFF))==0x80000000.toInt() }
 println("TOTAL $count passed")
}

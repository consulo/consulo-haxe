class Main {
     #if my_flag
    static   function helper( value:Int ):Void {
    trace(   "helper"  ,value+1 );
    }
     #end

     static function main() {
          #if js
         trace(   "js"  ,1+2 );
          var point=  {x:1,y:2};
          #elseif neko
           trace( "neko" );
          #else
         trace("other target"   );
          #end
          var mode = #if debug "debug" #else "release"   #end;
     }
}

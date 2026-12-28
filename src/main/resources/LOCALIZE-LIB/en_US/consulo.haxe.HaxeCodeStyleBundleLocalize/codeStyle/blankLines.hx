/*
 * File header comment.
 */
package foo.bar;
import a.b.SomeClass;
import a.b.SomeWidget;
using someUtil;
interface Drawable {}

interface Resizable {}
class Foo {


    static var shared:Int = 0;
    var counter:Int = 0;
    public var total:Int = 1;
    /** The label shown next to the total. */
    var label:String = "";
    var flag:Bool = false;
    public function new() {
    }
    public static function main() {

        trace("Hello!");
        switch (shared) {
            case 0:

                trace("zero");
            default:
                trace("other");
        }


    }

}
class Bar {}

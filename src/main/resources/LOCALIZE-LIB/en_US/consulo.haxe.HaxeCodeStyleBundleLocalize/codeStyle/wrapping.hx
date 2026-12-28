// a comment kept at the first column
/**
 * A component with one long method.
   Documentation lines reindent under the comment.
 */
class Foo extends BaseComponent implements Drawable implements Resizable implements Serializable implements Comparable implements Observable {
    /* a plain multi-line comment
           whose lines reindent under it */
    function fLong(argumentAlpha:Int, argumentBravo:Int, argumentCharlie:Int, argumentDelta:Int, argumentEcho:Int, argumentFoxtrot:Int):Int {
        var planets = ['mercury', 'venus', 'earth', 'mars', 'jupiter', 'saturn', 'uranus', 'neptune', 'ceres', 'pluto', 'haumea', 'makemake'];
        var shouted = planets.filter(word -> word.length > 4).map(word -> word.toUpperCase()).join(', ') + planets.join('; ') + 'end';
        var total = argumentAlpha + argumentBravo + argumentCharlie + argumentDelta + argumentEcho + argumentFoxtrot + planets.length;
        total = argumentAlpha * argumentBravo + argumentCharlie * argumentDelta + argumentEcho * argumentFoxtrot - shouted.length;
        var label = total > 100 ? 'a rather large total for such a small example' : 'a rather small total for such a large example';
        var grouped = (argumentAlpha + argumentBravo
                       + argumentCharlie);
        var first = 1, second = 2, third = 3;
        var ready = first > second && second > third || total > first && grouped > second || label.length > third;
        if (total > 6) total--;
        else total++;
        for (i in 0...3) total += i;
        while (total > 99) total -= 2;
        do total++ while (total < 5);
        try fLong(1, 2, 3, 4, 5, 6) catch (ignored:String) total = 0;
        switch (total) {
            case 0: total = 1;
            default: total = 2;
        }
        var pick = if (total > 3) 'many' else 'few';
        if (total == 0) {
        }
        var emptyCallback = function() {
        };
        var arrowCallback = () -> {
        };
        if (grouped > 1) {
            total += grouped;
        } else if (label.length > 3) {
            total -= grouped;
        } else {
            total = 0;
        }
        do {
            total--;
        } while (total > 99);
        try {
            fLong(total + 100, total + 200, total + 300, total + 400, total + 500, total + 600);
        } catch (ignored:String) {}
        #if debug
        trace('debug build');
        #else
        trace('release build');
        #end
        return
            total;
    }

    function fEmpty() {
    }

    function fQuick() return 'fast';

    function fMerge(base:{> Iterable<String>,
        var label:String;
    }) {
        return base.label;
    }

    public function new() {}
}

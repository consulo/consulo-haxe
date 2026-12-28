@:native("Foo")
@:keep
class Foo<T> {
    var items:Array<T>;
    var lookup:Map<Int, String>;

    function compute(a:Int, b:Int):Int {
        // running total of the sample
        var apply:Int -> Int = v -> v * 2;
        var twice:(Int) -> Int = apply;
        var point = {x: a, y: b};
        var flag = !(a == b) && a <= b || a != 0;
        var bits = (a & 3) ^ (b | 1) << 2 >> 1;
        var sum = a + b * 2 - b % 3;
        var pick = flag ? apply(sum) : -sum;
        var name = 'value ${pick} of ${sum + 1}';
        var head = items[0];
        var asInt = (head : Int);
        for (i in 0...3) {
            sum += i;
        }
        while (sum > 9) {
            sum -= 2;
        }
        do {
            sum++;
        } while (sum < 5);
        try {
            check(sum, name);
        } catch (e:String) {
            sum = 0;
        }
        switch (sum) {
            case 0:
                sum = 1;
            default:
                sum = 2;
        }
        if (sum > 1) {
            sum--;
        } else {
            sum++;
        }
        return sum + point.x + twice(1);
    }

    function check(v:Int, label:String) {}
}

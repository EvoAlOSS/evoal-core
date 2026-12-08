/**
 * The sold bicycles of a shop.
 */
module bicycles {
    types:
        /**
         * The material of the frame. The materials have no order.
         */
        nominal enum 'material' ( steel, aluminium, carbon );

        /**
         * The size of the frame, from the smallest to the largest one.
         */
        ordinal enum 'frame-size' ( small, medium, large, 'extra large' );

    data:
        /**
         * The material of the frame.
         */
        data 'frame' of enum 'material';

        /**
         * The height of the buyer in cm.
         */
        quotient real data 'height';

        /**
         * The size of the frame.
         */
        data 'size' of enum 'frame-size';
}
